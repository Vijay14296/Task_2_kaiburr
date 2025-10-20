package com.task1.kaiburr.service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import io.kubernetes.client.openapi.ApiClient;
import io.kubernetes.client.openapi.Configuration;
import io.kubernetes.client.openapi.apis.CoreV1Api;
import io.kubernetes.client.openapi.models.V1Pod;
import io.kubernetes.client.openapi.models.V1PodSpec;
import io.kubernetes.client.openapi.models.V1Container;
import io.kubernetes.client.openapi.models.V1ContainerStatus;
import io.kubernetes.client.openapi.models.V1ObjectMeta;
import io.kubernetes.client.openapi.models.V1PodStatus;
import io.kubernetes.client.util.Config;

import org.springframework.stereotype.Service;

import com.task1.kaiburr.model.Task;
import com.task1.kaiburr.model.TaskExecution;
import com.task1.kaiburr.repository.TaskRepository;

@Service
public class TaskService {
    private final TaskRepository repository;

    public TaskService(TaskRepository repository) {
        this.repository = repository;
    }

    public List<Task> getAllTasks() {
        return repository.findAll();
    }

    public Optional<Task> getTaskById(String id) {
        return repository.findById(id);
    }

    public Task saveTask(Task task) {
        validateCommand(task.getCommand());
        if (task.getTaskExecutions() == null) {
            task.setTaskExecutions(new ArrayList<>());
        }
        return repository.save(task);
    }

    public void deleteTask(String id) {
        repository.deleteById(id);
    }

    public List<Task> searchByName(String name) {
        return repository.findByNameContainingIgnoreCase(name);
    }

    public TaskExecution runTaskCommand(Task task) throws Exception {
        System.out.println("VIJAY: Starting runTaskCommand for task " + task.getId());

        validateCommand(task.getCommand());
        Date startTime = new Date();
        String logs = "";

        ApiClient client = Config.defaultClient();
        client.setDebugging(true); // Enable HTTP logging
        Configuration.setDefaultApiClient(client);
        CoreV1Api api = new CoreV1Api(client);
        System.out.println("[DEBUG] Kubernetes client initialized successfully");

        String podName = "task-pod-" + task.getId() + "-" + System.currentTimeMillis();
        String debugCommand = task.getCommand();

        V1Pod pod = new V1Pod()
                .metadata(new V1ObjectMeta().name(podName).namespace("default"))
                .spec(new V1PodSpec()
                        .serviceAccountName("task-runner")
                        .containers(Collections.singletonList(
                                new V1Container()
                                        .name("task-container")
                                        .image("busybox")
                                        .command(Arrays.asList("sh", "-c", debugCommand))))
                        .restartPolicy("Never"));

        System.out.println("[DEBUG] Prepared pod spec: " + podName);

        // Create pod
        api.createNamespacedPod("default", pod, null, null, null, null);
        System.out.println("[DEBUG] Pod creation call returned: " + podName);

        // ==== NEW: Wait until pod is visible to API server ====
        int prePollWait = 0;
        int maxPrePollWait = 10; // seconds
        while (prePollWait < maxPrePollWait) {
            try {
                api.readNamespacedPodStatus(podName, "default", null);
                System.out.println("[DEBUG] Pod is now visible to API server");
                break; // pod is found
            } catch (io.kubernetes.client.openapi.ApiException e) {
                System.out.println("[WARN] Pod not visible yet: HTTP " + e.getCode() + " | " + e.getResponseBody());
                Thread.sleep(1000);
                prePollWait++;
            }
        }

        // Wait for container termination
        V1ContainerStatus containerStatus = null;
        int waited = 0;
        int timeoutSeconds = 60;

        while (waited < timeoutSeconds) {
            try {
                V1Pod currentPod = api.readNamespacedPodStatus(podName, "default", null);
                if (currentPod.getStatus() != null &&
                        currentPod.getStatus().getContainerStatuses() != null &&
                        !currentPod.getStatus().getContainerStatuses().isEmpty()) {
                    containerStatus = currentPod.getStatus().getContainerStatuses().get(0);
                    if (containerStatus.getState() != null &&
                            containerStatus.getState().getTerminated() != null) {
                        System.out.println("[DEBUG] Container terminated with exit code: "
                                + containerStatus.getState().getTerminated().getExitCode());
                        break;
                    }
                }
            } catch (io.kubernetes.client.openapi.ApiException e) {
                System.out.println(
                        "[WARN] Could not read pod status yet: HTTP " + e.getCode() + " | " + e.getResponseBody());
            }
            Thread.sleep(1000);
            waited++;
        }

        if (containerStatus == null || containerStatus.getState().getTerminated() == null) {
            System.out.println("[WARN] Container did not terminate within timeout");
        }

        // Fetch logs
        try {
            logs = api.readNamespacedPodLog(
                    podName,
                    "default",
                    "task-container",
                    null, false, null, null, false, null, null, false);
            System.out.println("[DEBUG] Pod logs:\n" + logs);
        } catch (io.kubernetes.client.openapi.ApiException e) {
            System.out.println("[ERROR] Failed to fetch pod logs: HTTP " + e.getCode() + " | " + e.getResponseBody());
            e.printStackTrace();
        }

        // Save execution
        Date endTime = new Date();
        TaskExecution execution = new TaskExecution(startTime, endTime, logs);
        if (task.getTaskExecutions() == null)
            task.setTaskExecutions(new ArrayList<>());
        task.getTaskExecutions().add(execution);
        repository.save(task);
        System.out.println("[DEBUG] TaskExecution saved for task: " + task.getId());

        // Delete pod
        try {
            api.deleteNamespacedPod(podName, "default", null, null, null, null, null, null);
            System.out.println("[DEBUG] Pod deleted: " + podName);
        } catch (Exception e) {
            System.out.println("[WARN] Failed to delete pod: " + e.getMessage());
        }

        return execution;
    }

    private void validateCommand(String command) {
        if (command == null || command.isBlank()) {
            throw new IllegalArgumentException("Command cannot be empty");
        }
        String lower = command.toLowerCase();
        if (lower.contains("rm -rf") || lower.contains(":(){:|:&}")) {
            throw new IllegalArgumentException("Unsafe commands detected");
        }
    }

}
