package com.vpsfile.explorer

import com.jcraft.jsch.ChannelSftp
import com.jcraft.jsch.JSch
import com.jcraft.jsch.Session
import com.vpsfile.explorer.model.RemoteFile
import java.io.InputStream
import java.util.Vector

class SshClient(
    private val host: String,
    private val port: Int,
    private val username: String,
    private val password: String
) {
    private var session: Session? = null
    private var channel: ChannelSftp? = null

    fun connect() {
        val jsch = JSch()
        jsch.setKnownHosts(null)

        session = jsch.getSession(username, host, port).apply {
            setPassword(password)
            setConfig("StrictHostKeyChecking", "no")
            connect(15000)
        }

        channel = session?.openChannel("sftp") as ChannelSftp
        channel?.connect(10000)
    }

    fun listFiles(path: String): List<RemoteFile> {
        val entries = mutableListOf<RemoteFile>()
        val files = channel?.ls(path) ?: return entries

        @Suppress("UNCHECKED_CAST")
        (files as Vector<ChannelSftp.LsEntry>).forEach { entry ->
            val filename = entry.filename
            if (filename == "." || filename == "..") return@forEach

            val attrs = entry.attrs
            entries.add(
                RemoteFile(
                    name = filename,
                    path = if (path == "/") "/$filename" else "$path/$filename",
                    isDirectory = attrs.isDir,
                    size = attrs.size,
                    lastModified = attrs.mtime * 1000L,
                    permissions = attrs.permissionsToString()
                )
            )
        }
        return entries.sortedWith(compareByDescending<RemoteFile> { it.isDirectory }.thenBy { it.name })
    }

    fun downloadFile(remotePath: String): InputStream? {
        return try {
            channel?.get(remotePath)
        } catch (e: Exception) {
            null
        }
    }

    fun uploadFile(inputStream: InputStream, remotePath: String) {
        channel?.put(inputStream, remotePath)
    }

    fun deleteFile(path: String) {
        try {
            channel?.rm(path)
        } catch (e: Exception) {
            throw e
        }
    }

    fun deleteDirectory(path: String) {
        try {
            channel?.rmdir(path)
        } catch (e: Exception) {
            throw e
        }
    }

    fun renameFile(oldPath: String, newPath: String) {
        channel?.rename(oldPath, newPath)
    }

    fun createDirectory(path: String) {
        channel?.mkdir(path)
    }

    fun getHomeDirectory(): String {
        return channel?.pwd() ?: "/root"
    }

    fun disconnect() {
        try {
            channel?.disconnect()
            session?.disconnect()
        } catch (_: Exception) { }
    }

    fun isConnected(): Boolean = session?.isConnected == true && channel?.isConnected == true
}
