import logging
from flask import Flask, request, jsonify
import boto3
from botocore.exceptions import ClientError
import os
import sys

app = Flask(__name__)

logging.basicConfig(
    level=logging.INFO,
    format='%(asctime)s - %(name)s - %(levelname)s - %(message)s',
    handlers=[
        logging.StreamHandler(sys.stdout)
    ]
)
s3_bucket = os.getenv('AWS_S3_BUCKETNAME')
custom_endpoint = os.getenv('S3_ENDPOINT_URL')
if custom_endpoint:
    logging.info("Using custom S3 endpoint: %s", custom_endpoint)
    s3_client = boto3.client('s3', endpoint_url=custom_endpoint, config=boto3.session.Config(signature_version='s3v4'))
else:
    s3_client = boto3.client('s3', config=boto3.session.Config(signature_version='s3v4', region_name=os.getenv('AWS_REGION')))

@app.route('/generate_presigned_url', methods=['POST'])
def generate_presigned_url():
    """
    Generate a presigned URL for uploading an object to S3.

    Expects a JSON payload with the following keys:
    - namespace: The namespace of the pod.
    - pod_id: The ID of the pod.
    - log_name: The name of the log file.
    - run_id: The ID of the current run.
    - blob_name: The name of the blob to be uploaded.

    Returns:
        JSON response containing the presigned URL or an error message.
    """
    data = request.json
    logging.debug("New request: %s", data)
    required_keys = ["namespace", "pod_id", "log_name", "run_id", "blob_name"]
    if not all(key in data for key in required_keys):
        logging.debug("Missing keys: %s", [key for key in required_keys if key not in data])
        return jsonify({"error": "Missing required parameters"}), 400
    logging.debug("All required keys are present")
    namespace = data['namespace']
    pod_id = data['pod_id']
    log_name = data['log_name']
    run_id = data['run_id']
    blob_name = data['blob_name']

    object_key = f"{namespace}/{pod_id}/{log_name}/{run_id}/{blob_name}"
    logging.debug("Object key: %s", object_key)
    try:
        url = s3_client.generate_presigned_url(
            'put_object',
            Params={
                'Bucket': s3_bucket,
                'Key': object_key,
                'ContentType': 'application/octet-stream'
            },
            ExpiresIn=3600 # URL expires in 1 hour
        )
        logging.debug("Presigned URL: %s", url)
        return jsonify({"presigned_url": url}), 200
    except ClientError as e:
        logging.error("Error generating presigned URL: %s", str(e))
        return jsonify({"error": str(e)}), 500

if __name__ == "__main__":
    app.run(host="0.0.0.0", port=5000)