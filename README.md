# Microkernel Part 3 — Disk and File System Management

## Overview
An extension of a Java-based microkernel developed as part of ICSI-412: Operating Systems at the University at Albany, SUNY.

This project builds upon Microkernel Parts 1 and 2 by introducing simulated disk operations, file system management, hierarchical directories, and synchronized access to storage resources.

## Features
- Simulated block-based disk storage
- Disk read and write operations
- File creation, reading, writing, and deletion
- Hierarchical directory management
- Absolute and relative path handling
- File system entry management
- Process synchronization
- Interprocess communication (IPC)
- Round-robin process scheduling
- Disk and file system testing

## Project Components

| Class | Purpose |
|---|---|
| Disk | Implements simulated disk storage and block operations |
| Directory | Represents directories within the file system |
| File | Represents individual files |
| FileSystem | Manages file and directory operations |
| FileSystemEntry | Provides a common representation for files and directories |
| DiskTest | Tests disk read and write operations |
| FileSystemTest | Tests file system functionality |
| FileSystemTest2 | Tests additional file system operations |
| Kernel | Manages processes and scheduling |
| Process | Provides the foundation for individual processes |
| UserProcess | Supports process execution and synchronization |
| PCB | Stores process information and scheduling states |
| Message | Represents messages exchanged between processes |
| MessageQueue | Manages incoming and outgoing messages |
| MessageExchange | Routes messages between processes |
| Init | Initializes user processes |
| Idle | Runs when no other user process is runnable |
| Console | Handles console output |
| HelloWorld | Demonstrates process execution |
| GoodbyeWorld | Demonstrates process execution |
| Main | Initializes and starts the microkernel |

## Technologies
- Java
- IntelliJ IDEA
- File Systems
- Disk Management
- Multithreading
- Semaphores
- Process Scheduling
- Interprocess Communication
- Object-Oriented Programming
- Git and GitHub

## How to Run
1. Clone the repository.
2. Open the project in IntelliJ IDEA.
3. Configure a Java Development Kit (JDK).
4. Mark the src folder as the Sources Root if necessary.
5. Run Main.java.

## Testing
The project includes dedicated test classes for validating disk operations, file system functionality, directory management, and file access.

## Academic Context
Course: ICSI-412 — Operating Systems  
University: University at Albany, SUNY  
Semester: Fall 2026
