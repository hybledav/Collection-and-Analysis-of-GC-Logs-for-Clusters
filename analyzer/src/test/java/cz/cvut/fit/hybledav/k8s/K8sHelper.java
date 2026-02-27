package cz.cvut.fit.hybledav.k8s;

import cz.cvut.fit.hybledav.S3Tester;
import io.fabric8.kubernetes.api.model.*;
import io.fabric8.kubernetes.api.model.batch.v1.Job;
import io.fabric8.kubernetes.api.model.batch.v1.JobBuilder;
import io.fabric8.kubernetes.api.model.rbac.Role;
import io.fabric8.kubernetes.api.model.rbac.RoleBinding;
import io.fabric8.kubernetes.api.model.rbac.RoleBindingBuilder;
import io.fabric8.kubernetes.api.model.rbac.RoleBuilder;
import io.fabric8.kubernetes.client.KubernetesClient;
import io.fabric8.kubernetes.client.dsl.ScalableResource;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

public class K8sHelper {
    public static Container copyContainer(Container original, String name) {
        ContainerBuilder builder = new ContainerBuilder(original);
        Container copy = builder.withName(name).build();
        copy.getEnv().stream()
                .filter(envVar -> envVar.getName().equals("CONTAINER_ID"))
                .findFirst().get().setValue(name);
        return copy;
    }

    public static void createNamespaceIfNotExists(KubernetesClient client, String namespace) {
        if (!client.namespaces().list().getItems().stream().map(namespace1 -> namespace1.getMetadata().getName()).toList().contains(namespace)) {
            Namespace ns = new NamespaceBuilder()
                    .withNewMetadata()
                    .withName(namespace)
                    .endMetadata()
                    .build();

            client.resource(ns).create();
        }
    }

    public static void shutdownJobs(ScalableResource<Job> jobResource, Duration timeout) {
        if (jobResource.get() != null) {
            jobResource.delete();
            jobResource.waitUntilCondition(Objects::isNull, timeout.toMillis(), TimeUnit.MILLISECONDS);
        }
    }

    public static void setupRoles(KubernetesClient client, String namespace) {
        RoleBinding roleBinding = new RoleBindingBuilder()
                .withApiVersion("rbac.authorization.k8s.io/v1")
                .withKind("RoleBinding")
                .withNewMetadata()
                .withName("pod-reader-binding")
                .endMetadata()
                .addNewSubject()
                .withKind("ServiceAccount")
                .withName("default")
                .withNamespace(namespace)
                .endSubject()
                .withNewRoleRef()
                .withKind("Role")
                .withName("pod-reader")
                .withApiGroup("rbac.authorization.k8s.io")
                .endRoleRef()
                .build();
        Role role = new RoleBuilder()
                .withApiVersion("rbac.authorization.k8s.io/v1")
                .withKind("Role")
                .withNewMetadata()
                .withName("pod-reader")
                .endMetadata()
                .addNewRule()
                .withApiGroups("")
                .withResources("pods")
                .withVerbs("get", "list", "watch")
                .endRule()
                .build();
        client.rbac().roles().inNamespace(namespace).resource(role).serverSideApply();
        client.rbac().roleBindings().inNamespace(namespace).resource(roleBinding).serverSideApply();
    }

    public static Job buildJob(Duration uploadPeriod, S3Tester S3Tester, String workloadContainerName, String sidecarContainerName) {
        return new JobBuilder()
                .withApiVersion("batch/v1")
                .withKind("Job")
                .withNewMetadata()
                .withName("gc-log-transfer")
                .endMetadata()
                .withNewSpec()
                .withParallelism(1)
                .withCompletions(1)
                .withNewTemplate()
                .withNewSpec()
                .withRestartPolicy("Never")
                .addNewVolume()
                .withName("script-volume")
                .withNewConfigMap()
                .withName("script-configmap")
                .endConfigMap()
                .endVolume()
                .addNewVolume()
                .withName("shared-logs")
                .withNewEmptyDir()
                .endEmptyDir()
                .endVolume()
                .addNewContainer()
                .withName(workloadContainerName)
                .withImage("hybledav/" + workloadContainerName + ":latest")
                .withImagePullPolicy("IfNotPresent")
                .addNewVolumeMount()
                .withName("shared-logs")
                .withMountPath("/var/gclog")
                .endVolumeMount()
                .addNewEnv()
                .withName("CONTAINER_ID")
                .withValue(workloadContainerName)
                .endEnv()
                .addNewEnv()
                .withName("INPUT_FILE")
                .withValue("/app/zing.log")
                .endEnv()
                .addNewEnv()
                .withName("LINES")
                .withValue("20000")
                .endEnv()
                .endContainer()
                .addNewContainer()
                .withName("tailer")
                .withImage("hybledav/" + sidecarContainerName + ":latest")
                .withImagePullPolicy("IfNotPresent")
                .addNewVolumeMount()
                .withName("shared-logs")
                .withMountPath("/var/gclog")
                .endVolumeMount()
                .addNewEnv()
                .withName("ENABLE_CONTAINER_CHECK")
                .withValue("true")
                .endEnv()
                .addNewEnv()
                .withName("AWS_ENDPOINT_URL")
                .withValue("http://host.minikube.internal:" + S3Tester.getPort())
                .endEnv()
                .addNewEnv()
                .withName("AWS_ACCESS_KEY_ID")
                .withValue(S3Tester.getACCESS_KEY())
                .endEnv()
                .addNewEnv()
                .withName("AWS_SECRET_ACCESS_KEY")
                .withValue(S3Tester.getSECRET_KEY())
                .endEnv()
                .addNewEnv()
                .withName("AWS_S3_BUCKETNAME")
                .withValue(S3Tester.getBUCKET_NAME())
                .endEnv()
                .addNewEnv()
                .withName("COMPRESSION")
                .withValue("gzip")
                .endEnv()
                .addNewEnv()
                .withName("UPLOAD_INTERVAL")
                .withValue(uploadPeriod.getSeconds() + "")
                .endEnv()
                .addNewEnv()
                .withName("NAMESPACE")
                .withValueFrom(new EnvVarSourceBuilder()
                        .withFieldRef(new ObjectFieldSelectorBuilder()
                                .withFieldPath("metadata.namespace")
                                .build())
                        .build())
                .endEnv()
                .endContainer()
                .endSpec()
                .endTemplate()
                .endSpec()
                .build();
    }
}
