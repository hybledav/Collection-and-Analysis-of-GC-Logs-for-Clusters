import os
import time
import logging
import threading
from tempfile import NamedTemporaryFile
from uploader.CommonUploaderConfig import CommonUploaderConfig

class Collector:
    """
    A class to collect, compress and upload log files.

    This class reads logs from a specified file, compresses them (if enabled), and uploads them
    to persistent storage using either a presigned URL or direct S3 uploader.
    """
    def __init__(self, log_name):
        """
        Initializes the Collector class.

        :param log_name: The name of the log file to be processed.
        :type log_name: str
        """
        self.buffer = NamedTemporaryFile(delete=False)
        self.lock = threading.Lock()
        self.stop_event = threading.Event()
        self.run_id = int(time.time())

        self.compression = os.getenv("COMPRESSION", "none")
        logging.info(f"Compression: {self.compression}")
        self.compressor = self.get_compressor(self.compression)

        namespace = os.getenv("NAMESPACE", "default")
        logging.info(f"Namespace: {namespace}")
        pod_id = os.uname()[1].replace("-", "_")
        logging.info(f"Pod ID: {pod_id}")
        common_uploader_config = CommonUploaderConfig(namespace, pod_id, log_name, self.run_id, self.compression)
        self.uploader = self.get_uploader(common_uploader_config)

    def get_compressor(self, compression):
        """
        Returns the appropriate compressor based on the compression type.

        :param compression: The type of compression ('none', 'gzip', 'xz', 'zstd').
        :type compression: str
        :return: The compressor object or None if no compression.
        :rtype: object or None
        """
        if compression == 'none':
            return None
        elif compression == 'gzip':
            import gzip
            return gzip
        elif compression == 'xz':
            import lzma # lzma is the XZ format
            return lzma
        elif compression == 'zstd':
            import zstandard as zstd
            return zstd.ZstdCompressor()
        else:
            raise ValueError("Unsupported compression type. Use 'gzip', 'xz', or 'zstd'.")

    def get_uploader(self, common_uploader_config):
        """
        Returns the appropriate uploader based on the presence of a presigner URL.

        :param common_uploader_config: The common uploader configuration.
        :type common_uploader_config: CommonUploaderConfig
        :return: The uploader object.
        :rtype: object
        """
        presigner_url = os.getenv("PRESIGNER_URL", "")
        if presigner_url:
            logging.info(f"Presigner URL: {presigner_url}")
            from uploader.PresignerUploader import PresignerUploader
            return PresignerUploader(presigner_url, common_uploader_config)
        else:
            logging.info("No presigner URL provided, using direct S3 uploader.")
            from uploader.DirectS3Uploader import DirectS3Uploader
            return DirectS3Uploader(common_uploader_config)

    def upload_start_time(self):
        """
        Uploads the start time of the log processing.
        """
        content = str(self.run_id).encode()
        with NamedTemporaryFile(delete=True) as temp_buf:
            temp_buf.write(content)
            temp_buf.seek(0)
            self.uploader.upload(temp_buf, "start_time")

    def read_logs(self, logfile, stop_event):
        """
        Reads logs from the specified file and writes them to a buffer.

        :param logfile: The path to the log file.
        :type logfile: str
        :param stop_event: The event to signal stopping the thread.
        :type stop_event: threading.Event
        """
        if not os.path.exists(logfile):
            logging.error(f"Logfile does not exist: {logfile}")
            return

        try:
            with open(logfile, 'r') as f:
                while not stop_event.is_set():
                    line = f.readline()
                    if line:
                        with self.lock:
                            self.buffer.write(line.encode())
                    else:
                        try:
                            if os.stat(f.fileno()).st_ino != os.stat(logfile).st_ino:
                                f.close()
                                f = open(logfile, 'r')
                                logging.info("Detected file rotation, reopened file.")
                        except FileNotFoundError:
                            time.sleep(0.1) # log file was not created yet
                        time.sleep(0.1)

        except Exception as e:
            logging.error(f"Error while reading logs: {e}")

    def upload_buffer(self):
        """
        Uploads the content of the buffer, compressing it if necessary.
        """
        with self.lock:
            try:
                self.buffer.seek(0)
                if os.path.getsize(self.buffer.name) == 0:
                    logging.info("Empty buffer, skipping upload.")
                    return

                with NamedTemporaryFile(delete=True) as compressed_temp:
                    chunk_size = 1024 * 1024 * 15
                    if self.compression != 'none':
                        if self.compression == 'gzip':
                            with self.compressor.open(compressed_temp, 'wb') as f_compressed:
                                while True:
                                    chunk = self.buffer.read(chunk_size)
                                    if not chunk:
                                        break
                                    f_compressed.write(chunk)
                        elif self.compression == 'xz':
                            import lzma
                            with self.compressor.open(compressed_temp, 'wb', format=lzma.FORMAT_XZ) as f_compressed:
                                while True:
                                    chunk = self.buffer.read(chunk_size)
                                    if not chunk:
                                        break
                                    f_compressed.write(chunk)
                        elif self.compression == 'zstd':
                            with open(compressed_temp.name, 'wb') as f_out:
                                with self.compressor.stream_writer(f_out) as writer:
                                    while True:
                                        chunk = self.buffer.read(chunk_size)
                                        if not chunk:
                                            break
                                        writer.write(chunk)
                        else:
                            raise ValueError("Unsupported compression type.")
                    else:
                        while True:
                            chunk = self.buffer.read(chunk_size)
                            if not chunk:
                                break
                            compressed_temp.write(chunk)

                    compressed_temp.seek(0)
                    if self.uploader.upload(compressed_temp, int(time.time())):
                        logging.info("Upload successful!")
                        self.buffer.truncate(0)
                        self.buffer.seek(0)
                    else:
                        logging.warning("Upload failed.")
            except Exception as e:
                logging.error(f"Error during log upload: {e}")

    def upload_logs(self, logfile, stop_event):
        """
        Continuously reads logs and uploads them at regular intervals.

        :param logfile: The path to the log file.
        :type logfile: str
        :param stop_event: The event to signal stopping the thread.
        :type stop_event: threading.Event
        """
        upload_interval = int(os.getenv("UPLOAD_INTERVAL", "60"))

        self.upload_start_time()

        read_thread = threading.Thread(target=self.read_logs, args=(logfile, stop_event))
        read_thread.start()

        while not stop_event.is_set():
            if stop_event.wait(timeout=upload_interval):
                logging.info("Received stop signal, final upload in progress...")
                self.upload_buffer()
                logging.info("Exiting!")
                break
            self.upload_buffer()