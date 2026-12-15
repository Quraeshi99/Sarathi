package com.quraeshi.sarathi.service.accessibility

import com.quraeshi.sarathi.core.agent.ScreenObserver
import com.quraeshi.sarathi.core.common.result.AppError
import com.quraeshi.sarathi.core.common.result.ErrorCode
import com.quraeshi.sarathi.core.common.result.Outcome
import com.quraeshi.sarathi.core.model.action.ScreenSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Reads the active window into a bounded snapshot.
 *
 * A window that exposes no root node is treated as protected: secure apps such as banking and
 * password managers return no hierarchy, and the guard must fail closed instead of guessing.
 */
class ScreenSnapshotReader(
    private val serviceProvider: () -> SarathiAccessibilityService? = { AccessibilityBridge.current() },
    private val treeBuilder: NodeTreeBuilder = NodeTreeBuilder(),
    private val clock: () -> Long = System::currentTimeMillis,
) : ScreenObserver {
    override suspend fun capture(): Outcome<ScreenSnapshot> {
        val service =
            serviceProvider()
                ?: return Outcome.Failure(
                    AppError(
                        code = ErrorCode.PERMISSION,
                        message = "Turn on the Sarathi accessibility service so I can see the screen.",
                    ),
                )

        return withContext(Dispatchers.Main.immediate) {
            val root = service.rootInActiveWindow
            if (root == null) {
                Outcome.Success(
                    ScreenSnapshot(
                        packageName = null,
                        isSecure = true,
                        nodes = emptyList(),
                        capturedAtMillis = clock(),
                    ),
                )
            } else {
                val nodes = treeBuilder.build(AndroidNode(root))
                Outcome.Success(
                    ScreenSnapshot(
                        packageName = root.packageName?.toString(),
                        isSecure = nodes.any { node -> node.password },
                        nodes = nodes,
                        capturedAtMillis = clock(),
                    ),
                )
            }
        }
    }
}
