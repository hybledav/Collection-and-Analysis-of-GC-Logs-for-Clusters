import os
import signal
import time
import threading
import logging
import sys
from pathlib import Path
from Collector import Collector
from concurrent.futures import ThreadPoolExecutor
from kubernetes import client, config

LOG_DIR = "/var/gclog"
proceededFiles = {}
IGNORE_CONTAINER_NAME = "tailer"
logging.basicConfig(
    level=logging.INFO,
    format='%(asctime)s - %(name)s - %(levelname)s - %(message)s',
    handlers=[
        logging.StreamHandler(sys.stdout)
    ]
)

def are_all_containers_completed(namespace="default", ignore_container_name="tailer"):
    """
    Check if containers in the running pod are completed, ignoring a specific container.

    Args:
        namespace (str): The namespace to check. Defaults to "default".
        ignore_container_name (str): The name of the container to ignore. Defaults to "tailer", (itself).

    Returns:
        bool: True if all containers are completed, False otherwise.
    """
    try:
        config.load_incluster_config()
    except Exception as e:
        print(f"Failed to load Kubernetes config, make sure the pod-reader.yaml is applied: {e}")
        return False

    pod_name = os.getenv("HOSTNAME")
    api = client.CoreV1Api()

    try:
        pod = api.read_namespaced_pod(name=pod_name, namespace=namespace)
    except client.exceptions.ApiException as e:
        print(f"Error fetching pod details, make sure the pod-reader.yaml is applied: {e}")
        return False

    container_statuses = pod.status.container_statuses
    for container_status in container_statuses:
        if container_status.name == ignore_container_name:
            continue

        state = container_status.state
        if not state.terminated:
            return False

    print("All containers are terminated.")
    return True

def cleanup_threads():
    """
    Clean up all active threads and exit the program.
    """
    print("Cleaning up all active threads...")
    for logname, (future, stop_event) in proceededFiles.items():
        print(f"Stopping collector thread for log: {logname}")
        stop_event.set()
        future.result()
    print("Cleanup complete. Exiting.")
    os._exit(0)

def process_log(logfile, logname, stop_event):
    """
    Process a log file in a separate thread.

    Args:
        logfile (Path): The path to the log file.
        logname (str): The name of the log.
        stop_event (threading.Event): The event to signal stopping the thread.
    """
    print(f"Starting thread for log: {logname}")
    uploader = Collector(logname)
    uploader.upload_logs(logfile, stop_event)

if __name__ == "__main__":
    def signal_handler(*_):
        cleanup_threads()

    signal.signal(signal.SIGTERM, signal_handler)
    signal.signal(signal.SIGINT, signal_handler)

    namespace = os.getenv("NAMESPACE", "default")
    container_check_enabled = os.getenv("ENABLE_CONTAINER_CHECK", False)
    print(f"Container check enabled: {container_check_enabled}")
    start_time = time.time()
    with ThreadPoolExecutor(max_workers=10) as executor:
        while True:
            containers_completed = False
            if container_check_enabled and time.time() - start_time > 30:
                containers_completed = are_all_containers_completed(namespace, IGNORE_CONTAINER_NAME)
            for logfile in Path(LOG_DIR).rglob("*"):
                if logfile.is_file() and logfile.suffix == ".log":
                    logname = logfile.stem
                    if logname not in proceededFiles:
                        stop_event = threading.Event()
                        future = executor.submit(process_log, logfile, logname, stop_event)
                        proceededFiles[logname] = (future, stop_event)
                        containers_completed = False

            if containers_completed:
                print("All containers are terminated")
                cleanup_threads()

            time.sleep(1)