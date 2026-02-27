package cz.cvut.fit.hybledav.k8s;

import com.google.common.base.Stopwatch;
import io.fabric8.kubernetes.api.model.ContainerState;
import io.fabric8.kubernetes.api.model.ContainerStatus;
import io.fabric8.kubernetes.api.model.Pod;
import io.fabric8.kubernetes.api.model.batch.v1.Job;
import io.fabric8.kubernetes.api.model.batch.v1.JobStatus;
import io.fabric8.kubernetes.client.KubernetesClient;
import org.slf4j.Logger;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeoutException;
import java.util.function.Predicate;

public class WaitingHelper {
    public enum WaitingConditions {
        JOB, WORKLOAD
    }

    public enum WaitingStrategy {
        BUSY_WAIT, WAITABLE
    }

    public static long calculateSecondsTimeout(Integer podCount, Integer containerCount) {
        return ((long) podCount * containerCount) * 40 + 140;
    }

    public static boolean jobIsFinished(KubernetesClient client, String namespace, String jobName) {
        JobStatus status = client.batch().v1().jobs().inNamespace(namespace).withName(jobName).get().getStatus();
        if (status == null) {
            return false;
        }

        Integer succeeded = status.getSucceeded();
        return succeeded != null && succeeded > 0;
    }

    public static boolean allWorkloadsFinished(KubernetesClient client, List<String> workloadNames, String namespace, String jobName) {
        Job job = client.batch().v1().jobs().inNamespace(namespace).withName(jobName).get();

        List<Pod> pods = client.pods().inNamespace(namespace)
                .list()
                .getItems()
                .stream()
                .filter(pod -> pod.getMetadata().getOwnerReferences().stream()
                        .anyMatch(ref -> ref.getName().equals(job.getMetadata().getName())))
                .toList();

        for (Pod pod : pods) {
            for (String workloadName : workloadNames) {
                Optional<ContainerStatus> containerStatus = pod.getStatus().getContainerStatuses().stream()
                        .filter(status -> status.getName().equals(workloadName))
                        .findFirst();

                if (containerStatus.isEmpty()) {
                    return false;
                }

                ContainerState state = containerStatus.get().getState();
                if (state == null || state.getTerminated() == null) {
                    return false;
                }

                String reason = state.getTerminated().getReason();
                if (!"Completed".equals(reason)) {
                    return false;
                }
            }
        }
        return true;
    }

    public static void busyWait(Predicate<Job> predicate, long secondsTimeout, Job job, Logger logger) throws InterruptedException, TimeoutException {
        Stopwatch timeout = Stopwatch.createStarted();
        while (!predicate.test(job)) {
            if (timeout.elapsed().toSeconds() > secondsTimeout) {
                logger.info("Waited for {} seconds", secondsTimeout);
                throw new TimeoutException("Timed out waiting for job " + job.getMetadata().getName());
            }
            logger.info("checked predicate");
            Thread.sleep(5000);
        }
    }
}
