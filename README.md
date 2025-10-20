
# 🧠 Kaiburr Task 2 — Kubernetes Deployment of Task Management API

## 📋 Overview

This project demonstrates the **Kubernetes deployment** of the Task Management REST API (from Task 1) with **MongoDB** using **persistent storage**.  

The application is deployed in a **single-node Kubernetes cluster** (Docker Desktop) and exposes endpoints via a **NodePort service**. Task execution commands run in **separate pods programmatically** via the Kubernetes API. Demo Video included in root.

---

## ⚙️ Features and Endpoints

| Method | Endpoint | Description |
|:------:|:----------|:-------------|
| **GET** | `/tasks` | Returns all tasks. |
| **GET** | `/tasks/{id}` | Returns a specific task by ID. |
| **PUT** | `/tasks` | Creates or updates a task. |
| **DELETE** | `/tasks/{id}` | Deletes a task by ID. |
| **GET** | `/tasks/find?name={string}` | Finds tasks by name. |
| **PUT** | `/tasks/{id}/run` | Executes a task command in a separate Kubernetes pod. |

---

## 🧩 Technology Stack

- **Java 25+**  
- **Spring Boot 3.5.6**  
- **MongoDB** (running in Kubernetes pod with PVC)  
- **Kubernetes** (Docker Desktop)  
- **Docker** (for container images)  
- **Postman / curl** for testing  

---

## 🏗️ Project Setup and Execution

### 1. Clone the Repository
```bash
git clone https://github.com/Vijay14296/Task_2_kaiburr.git
````

### 2. Build Docker Image

```bash
docker build -t task1-app:latest .
```

### 3. Apply Kubernetes Manifests

```bash
kubectl apply -f k8s/task-runner-sa.yaml
kubectl apply -f k8s/task-runner-role.yaml
kubectl apply -f k8s/task-runner-rolebinding.yaml
kubectl apply -f k8s/mongodb.yaml
kubectl apply -f k8s/deployment.yaml
kubectl apply -f k8s/service.yaml
```

### 4. Verify Resources

```bash
kubectl get pods
kubectl get pvc
kubectl get svc
kubectl describe pod <mongodb-pod-name>
```

**Screenshots placeholder:**

* Pods running
* PVC bound
* NodePort service

---

## 🚀 Test Application Endpoints

> **Replace `<NODEPORT>` with the actual NodePort from `kubectl get svc task1-service`.**

### 1. Get All Tasks

```bash
curl http://localhost:<NODEPORT>/tasks
```
📸 Screenshot:
![Get Tasks](./screenshots/get_tasks.png)


### 2. Execute Task Command (PUT TaskExecution)

📸 Screenshot:
![PUT TaskExecution](./screenshots/run_task.png)

## 📦 MongoDB Pod & Persistent Storage

### 1. PVC Verification

```bash
kubectl get pvc
```
📸 Screenshot:
![`Bound` status](./screenshots/get_pvc.png)

### 2. Kubernetes Pods Status
```bash
kubectl get pods -o wide
```
📸 Screenshot:
![`Pod` status](./screenshots/get_pods.png)
---
### 3.Services (NodePort) Verification
```bash
kubectl get svc

```
📸 Screenshot:
![`Service` Verification](./screenshots/get_svc.png)
## 📋 Notes

* All MongoDB connection details are taken from **environment variables** in the Spring Boot deployment.
* Busybox is used to run commands in separate Kubernetes pods for `PUT /tasks/{id}/run`.
* NodePort exposes the application to the host machine for testing.

---

## 🖼️ Screenshots

**Add all screenshots in `/screenshots` folder** 

---

## 📅 Author & Submission

* **Name:** A S Vijay
* **Date:** 20 October 2025
* **GitHub:** [github.com/Vijay14296](https://github.com/Vijay14296)

---

## 🏁 Conclusion

Task 2 is complete. The Spring Boot application is fully deployed on Kubernetes, MongoDB uses persistent storage, endpoints are reachable from the host, and `PUT TaskExecution` works as expected.


