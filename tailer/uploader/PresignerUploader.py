import requests
import logging
import os

class PresignerUploader:
    """
    A class to handle uploads using presigned URLs.

    Attributes:
        compression (str): The type of compression used.
        presigner_url (str): The URL to request presigned URLs.
        data_template (dict): The template data for the presigned URL request.
    """

    def __init__(self, presigner_url, config):
        """
        Initializes the PresignerUploader class with the specified configuration.

        Args:
            presigner_url (str): The URL to request presigned URLs.
            config (CommonUploaderConfig): The common uploader configuration.
        """
        self.compression = config.compression
        self.presigner_url = presigner_url
        self.data_template = {
            "log_name": config.log_name,
            "namespace": config.namespace,
            "pod_id": config.pod_id,
            "run_id": config.run_id
        }

    def upload(self, buffer, upload_index):
        """
        Uploads the content of the buffer using a presigned URL.

        Args:
            buffer (NamedTemporaryFile): The buffer containing the data to upload.
            upload_index (int): The index of the upload.

        Returns:
            bool: True if the upload was successful, False otherwise.
        """
        data = self.data_template.copy()
        data["blob_name"] = upload_index

        try:
            response = requests.post(f"{self.presigner_url}/generate_presigned_url", json=data)
            response.raise_for_status()
            pre_signed_url = response.json().get("presigned_url")

            if not pre_signed_url:
                logging.error(f"No presigned URL received for {upload_index}")
                return False

            with open(buffer.name, 'rb') as stream:
                headers = {
                    'Content-Type': 'application/octet-stream',
                    'Content-Length': str(os.path.getsize(buffer.name)),
                }

                if self.compression is not None:
                    headers['Content-Encoding'] = self.compression

                put_response = requests.put(pre_signed_url, data=stream, headers=headers)
                put_response.raise_for_status()
                logging.info(f"Uploaded via presigned URL: {upload_index}")
                return True
        except requests.exceptions.RequestException as e:
            logging.error(f"Presigner request failed: {e}")
            return False