class CommonUploaderConfig:
    """
    A class to hold common configuration for the uploader.

    Attributes:
        namespace (str): The namespace in which the pod is running.
        pod_id (str): The ID of the pod.
        log_name (str): The name of the log file.
        run_id (int): The ID of the current run.
        compression (str): The type of compression used.
    """

    def __init__(self, namespace, pod_id, log_name, run_id, compression):
        """
        Initializes the CommonUploaderConfig class with the specified parameters.

        Args:
            namespace (str): The namespace in which the pod is running.
            pod_id (str): The ID of the pod.
            log_name (str): The name of the log file.
            run_id (int): The ID of the current run.
            compression (str): The type of compression used.
        """
        self.namespace = namespace
        self.pod_id = pod_id
        self.log_name = log_name
        self.run_id = run_id
        self.compression = compression