import boto3
import os
import logging

class DirectS3Uploader:
    """
    A class to handle direct uploads to an S3 bucket.

    Attributes:
        s3 (boto3.client): The S3 client.
        bucket_name (str): The name of the S3 bucket.
        object_prefix (str): The prefix for the S3 object key.
        compression (str): The type of compression used.
    """

    def __init__(self, config):
        """
        Initializes the DirectS3Uploader class with the specified configuration.

        Args:
            config (CommonUploaderConfig): The common uploader configuration.
        """
        self.s3 = boto3.client('s3')

        self.bucket_name = os.getenv("AWS_S3_BUCKETNAME", "")
        if not self.bucket_name:
            raise ValueError("AWS_S3_BUCKETNAME is not set.")

        self.object_prefix = f"{config.namespace}/{config.pod_id}/{config.log_name}/{config.run_id}"
        self.compression = config.compression

    def upload(self, buffer, upload_index):
        """
        Uploads the content of the buffer to the S3 bucket.

        Args:
            buffer (NamedTemporaryFile): The buffer containing the data to upload.
            upload_index (int): The index of the upload.

        Returns:
            bool: True if the upload was successful, False otherwise.
        """
        object_key = f"{self.object_prefix}/{upload_index}"
        try:
            extraArgs = {}
            if self.compression is not None:
                extraArgs['ContentEncoding'] = self.compression
            self.s3.upload_file(buffer.name, self.bucket_name, object_key, ExtraArgs=extraArgs)
            logging.info(f"Uploaded to S3: {object_key}")
            return True
        except Exception as e:
            logging.error(f"S3 upload failed: {e}")
            return False