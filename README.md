# TaskMesh

A Fault-Tolerant Distributed Workflow Orchestration Engine.

## Project Overview

TaskMesh is a distributed software system designed to schedule, coordinate, and monitor multi-step background workflows across multiple worker nodes. It models workflows as collections of tasks with defined execution dependencies, enabling asynchronous work to run reliably while tracking progress and handling failures systematically.

## Problem Statement

Modern backend applications often rely on chains of dependent background tasks such as data processing, report generation, and service integrations. Managing these tasks with simple queues or isolated scripts becomes difficult as workflows grow:

- **Dependency Management:** Ensuring tasks execute only after their prerequisite steps succeed is error-prone when handled manually.
- **Failure Handling:** Worker crashes, network timeouts, or transient errors can leave workflows stuck in inconsistent or partially completed states.
- **Scalability and Coordination:** Distributing work across multiple processes introduces challenges around task assignment, duplicate execution prevention, and progress visibility.
- **Durability:** Without persistent state tracking, restarting a service or losing a node can erase execution history and make recovery difficult.

## Proposed Solution

TaskMesh is designed to address these challenges through a decoupled architecture built around three core components:

- **Coordinator:** Manages workflow definitions, evaluates task dependencies, dispatches ready tasks to available workers, tracks execution states, and coordinates retries when failures occur.
- **Distributed Workers:** Execute assigned background tasks independently and report status updates and results back to the coordinator over high-performance RPC channels, allowing workload capacity to scale horizontally.
- **Persistent Storage:** Records workflow definitions, task states, execution attempts, and dependency metadata durably so that system state survives restarts and supports recovery from transient or node-level failures.

Together with a planned web interface, this architecture aims to provide predictable execution, fault tolerance, and clear operational visibility for complex background workflows.

## Technology Stack

| Technology | Purpose |
| --- | --- |
| **Java** | Core programming language for building the coordinator and worker services. |
| **Spring Boot** | Application framework for developing the backend orchestration services and APIs. |
| **React** | Frontend library for building the workflow monitoring and management interface. |
| **Tailwind CSS** | Utility-first CSS framework for styling the web dashboard consistently and efficiently. |
| **Neon PostgreSQL** | Serverless PostgreSQL database for durable persistence of workflows, tasks, and execution state. |
| **Spring Data JPA** | Object-relational mapping and repository layer for interacting with PostgreSQL. |
| **gRPC** | High-performance RPC framework for communication between the coordinator and distributed workers. |
| **Protocol Buffers** | Interface definition language and binary serialization format for gRPC service contracts and messages. |
| **Maven** | Build automation and dependency management tool for the Java services. |
| **Docker** | Containerization platform for packaging and running services consistently across environments. |
