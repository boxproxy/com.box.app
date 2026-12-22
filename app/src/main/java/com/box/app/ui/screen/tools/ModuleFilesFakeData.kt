package com.box.app.ui.screen.tools

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList

private var nextModuleFileNodeId = 0L

class ModuleFileNode(
    initialName: String,
    val isDirectory: Boolean,
    initialChildren: List<ModuleFileNode> = emptyList()
) {
    val id: Long = nextModuleFileNodeId++
    var name by mutableStateOf(initialName)
    val children: SnapshotStateList<ModuleFileNode> = initialChildren.toMutableStateList()
}

fun buildFakeModuleFilesRoot(): ModuleFileNode {
    return directory(
        "root",
        directory(
            "bin",
            file("mihomo"),
            file("mihomosmart"),
            file("sing-box"),
            file("xray"),
            file("v2fly"),
            file("hysteria")
        ),
        directory(
            "run",
            file("box.log"),
            file("service.log"),
            file("update.log")
        ),
        file("default.yaml"),
        file("smart.yaml"),
        file("sing-box.json"),
        file("xray.json"),
        file("v2fly.json"),
        file("custom.sh"),
        file("network.cfg")
    )
}

fun sortModuleFileNodes(nodes: List<ModuleFileNode>): List<ModuleFileNode> {
    return nodes.sortedWith(
        compareByDescending<ModuleFileNode> { it.isDirectory }
            .thenBy { it.name.lowercase() }
    )
}

private fun directory(
    name: String,
    vararg children: ModuleFileNode
): ModuleFileNode = ModuleFileNode(
    initialName = name,
    isDirectory = true,
    initialChildren = children.toList()
)

private fun file(name: String): ModuleFileNode = ModuleFileNode(
    initialName = name,
    isDirectory = false
)
