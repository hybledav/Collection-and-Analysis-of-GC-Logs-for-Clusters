# User guide - Collection and Analysis of GC Logs for Clusters

This guide will try to help you set up all the necessary components for collecting and analyzing GC logs in a Kubernetes cluster. 
The system consists of the following components:

![overview](documents/diagram.png)

---

## 1. Tailer Setup
To deploy Tailer, add it as a sidecar container alongside your main container. 
Ensure you create and mount a shared volume for wanted logs. Tailer only tails files with `.log` suffix!

### Example Kubernetes Deployment:
```yaml
apiVersion: apps/v1
kind: Deployment # or Job
spec:
  template:
    spec:
      volumes:
        - name: shared-logs
          emptyDir: {} # Temporary storage for shared logs
      containers:
        - name: your-container
          image: your-image
          volumeMounts:
            - name: shared-logs
              mountPath: /my-path-for-gc-logs # Mount shared volume for GC logs
          command: ["java"]
          args: [
            "-Xlog:gc*,safepoint:file=/my-path-for-gc-logs/my-container.log", # Output GC logs into the configured volume with .log suffix
            "-jar",
            "myApp.jar"
          ]

        - name: tailer
          image: hybledav/tailer:latest
          volumeMounts:
            - name: shared-logs
              mountPath: /var/gclog # Ensure logs are accessible by Tailer by mounting them to /var/gclog
          env:
            - name: ENABLE_CONTAINER_CHECK
              value: "true" # Only for Jobs! Enable k8s/pod-reader.yaml binding and role.
            - name: UPLOAD_INTERVAL
              value: "10" # Chunk upload interval in seconds
            
            # If using Presigner
            - name: PRESIGNER_URL
              value: "http://presigner-service"
            # If using AWS credentials
            - name: AWS_REGION
              value: "your_region"
            - name: AWS_S3_BUCKETNAME
              value: "your-bucket-name"
            # + AWS keys or service account
                        
            - name: COMPRESSION
              value: "zstd" # Use zstd, gzip, xz, or none
              
            - name: NAMESPACE
              valueFrom:
                fieldRef:
                  fieldPath: metadata.namespace
```

---

## 2. Presigner Setup (Optional)
If Tailer lacks AWS credentials, deploy a Presigner service and configure `PRESIGNER_URL` in Tailer.

### Kubernetes Deployment for Presigner:
```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: presigner
spec:
  replicas: 1
  selector:
    matchLabels:
      app: presigner
  template:
    metadata:
      labels:
        app: presigner
    spec:
      containers:
        - name: presigner
          image: hybledav/presigner:latest
          ports:
            - containerPort: 5000
          env:
            - name: AWS_S3_BUCKETNAME
              value: "your-bucket-name"
            - name: AWS_REGION
              value: "your_region"
          
            # + AWS keys or service account
        
            - name: NAMESPACE
              valueFrom:
                fieldRef:
                  fieldPath: metadata.namespace
```

### Service for Presigner:
```yaml
apiVersion: v1
kind: Service
metadata:
  name: presigner-service
spec:
  selector:
    app: presigner
  ports:
    - protocol: TCP
      port: 80
      targetPort: 5000
  type: ClusterIP
```

---

## 3. AWS Lambda Setup
Create three AWS Lambda functions with access to an AWS S3 bucket:
- **Lister:** `cz.cvut.fit.hybledav.consolidator.lister::handleRequest`
- **Timeline:** `cz.cvut.fit.hybledav.consolidator.timeline::handleRequest`
- **Consolidator:** `cz.cvut.fit.hybledav.consolidator.consolidator::handleRequest`

Either build a shadow JAR of the `consolidator` module or use prebuilt `consolidator/consolidator-shadowJar.jar` and set it as the source code for these functions. Ensure they have the necessary IAM roles to access the S3 bucket.

---

## 4. Analyzer Setup
Deploy the analyzer as a Kubernetes deployment.

### Kubernetes Deployment for Analyzer:
```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: analyzer
spec:
  replicas: 1
  selector:
    matchLabels:
      app: analyzer
  template:
    metadata:
      labels:
        app: analyzer
    spec:
      containers:
        - name: analyzer
          image: hybledav/analyzer:latest
          ports:
            - containerPort: 8080
          env:
            - name: AWS_S3_BUCKETNAME
              value: "your-bucket-name"

            # Lambda setup            
            - name: LAMBDA_LISTER_NAME
              value: "List" # Name of the Lister Lambda function
            - name: LAMBDA_TIMELINE_NAME
              value: "Timeline" # Name of the Timeline Lambda function
            - name: LAMBDA_CONSOLIDATOR_NAME
              value: "Consolidate" # Name of the Consolidator Lambda function
          
            # + AWS keys or service account
          
            # Jifa - backend and front end can be the same!
            - name: JIFA_URL_FRONTEND # accessible by analysts via browser
              value: "your-jifa-url" 
            - name: JIFA_URL_BACKEND # accessible from kubernetes pod
              value: "http://jifa-service.jifa.svc.cluster.local" # default Jifa k8s installation

            # GC EASY
            - name: GC_EASY_API_KEY
              value: "your-api-key"

```

### Service for Analyzer:
```yaml
apiVersion: v1
kind: Service
metadata:
  name: analyzer-service
spec:
  selector:
    app: analyzer
  ports:
    - protocol: TCP
      port: 80
      targetPort: 8080
  type: ClusterIP
```

---

## 5. AWS Credentials
You can provide AWS credentials in multiple ways. The application use default SDK chain of credentials providers. Main two tested options are:
1. **Using a Service Account:** Create a Kubernetes service account with proper IAM permissions and bind it to the deployment. Examples can be found in the `k8s` directory.
2. **Using Environment Variables:** Add AWS credentials in `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY` as environment variables in your deployment files.

For more details, refer to: [AWS Java SDK Credentials](https://docs.aws.amazon.com/sdk-for-java/v1/developer-guide/credentials.html).

---

## 6. Eclipse Jifa Setup

For Jifa setup, refer to the [Jifa repository](https://eclipse-jifa.github.io/jifa/). Recommended setup is to deploy Jifa in a cluster via following their [official guide](https://eclipse-jifa.github.io/jifa/guide/deployment.html#deploy-a-cluster).

---

Docker images for Tailer, Presigner, and Analyzer can be found on [Docker Hub](https://hub.docker.com/u/hybledav).

System is documented in the [docs](docs) directory.

Entire system is licensed under the MIT License. See [LICENSE](LICENSE) for more details. Third-party licences can be found in [THIRD_PARTY_LICENSES.txt](THIRD_PARTY_LICENSES.txt).

This software was developed with the support of the Faculty of Information Technology, Czech Technical University in Prague, fit.cvut.cz

![](./logo_FIT.svg)