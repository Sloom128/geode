package xyz.tifu.geode.models

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import xyz.tifu.geode.GeodeApp

/** Picks the coder or the general model for a prompt. No model is loaded to decide. */
object Router {
    private val code = Regex(
        "```|\\b(code|coding|script|bug|debug|compile|build|error|exception|segfault|function|kotlin|java|python|rust|" +
        "bash|shell|terminal|termux|linux|adb|apt|pkg|git|gradle|cmake|makefile|regex|json|yaml|sql|api|kernel|" +
        "magisk|ksu|lsposed|chmod|grep|sed|awk|patch|refactor)\\b|\\.(c|h|cpp|py|sh|kt|java|rs|js|ts)\\b",
        RegexOption.IGNORE_CASE)
    private val followUp = Regex("^(now|also|and|fix|continue|again|try|run|why|it)\\b", RegexOption.IGNORE_CASE)

    suspend fun route(app: GeodeApp, prompt: String) {
        val s = app.settings.flow.first()
        if (app.selectedProvider() != null) return
        val wantCode = when {
            prompt.startsWith("!code") -> true
            prompt.startsWith("!chat") -> false
            prompt.startsWith("/") -> return
            code.containsMatchIn(prompt) -> true
            prompt.length < 60 && followUp.containsMatchIn(prompt) -> return
            else -> false
        }
        val models = withContext(Dispatchers.IO) { ModelStore(app).installed() }
        val target = models.firstOrNull {
            val t = it.title.lowercase()
            if (wantCode) "coder" in t else "bonsai" in t && "9" in t
        } ?: return
        if (target.id != s.selectedModel) app.settings.setSelectedModel(target.id)
    }
}
