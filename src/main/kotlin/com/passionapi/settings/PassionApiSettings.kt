package com.passionapi.settings

import com.intellij.openapi.Disposable
import com.intellij.openapi.components.Service
import com.intellij.openapi.project.Project
import com.intellij.util.Alarm
import com.passionapi.store.ProjectStorage

/**
 * 项目级设置。所有内容写到项目根目录下的 `.passionApi/settings.json`，
 * 不再放进 `.idea`，这样不同项目各自独立、可以直接拷贝走。
 */
@Service(Service.Level.PROJECT)
class PassionApiSettings(private val project: Project) : Disposable {

    class Header {
        var name: String = ""
        var value: String = ""
        var enabled: Boolean = true
    }

    class Env {
        var name: String = "dev"
        var baseUrl: String = "http://localhost:8080"
        var headers: MutableList<Header> = mutableListOf()
    }

    class Variable {
        var name: String = ""
        var value: String = ""
    }

    /** 可复用的参数：常用参数库与接口自定义参数共用同一结构。 */
    class SavedParam {
        var name: String = ""
        var value: String = ""
        var location: String = "query"
        var comment: String = ""
        var enabled: Boolean = true
    }

    class HeaderRow {
        var name: String = ""
        var value: String = ""
        var enabled: Boolean = true
        var global: Boolean = false
    }

    /** 每个接口一份草稿，避免切换接口或重启 IDE 后填过的参数丢失。 */
    class Draft {
        var path: MutableMap<String, String> = mutableMapOf()
        var query: MutableMap<String, String> = mutableMapOf()
        var form: MutableMap<String, String> = mutableMapOf()
        var headers: MutableList<HeaderRow> = mutableListOf()
        var custom: MutableList<SavedParam> = mutableListOf()
        var enabled: MutableMap<String, Boolean> = mutableMapOf()
        var body: String = ""
        var bodyMode: String = "json"
        var method: String = ""
        var url: String = ""
        var urlCustom: Boolean = false
    }

    class History {
        var endpointId: String = ""
        var method: String = "GET"
        var path: String = ""
        var url: String = ""
        var status: Int = 0
        var ok: Boolean = true
        var time: Long = 0
        var at: Long = 0
    }

    class State {
        var environments: MutableList<Env> = mutableListOf(Env())
        var activeEnv: String = "dev"
        var variables: MutableList<Variable> = mutableListOf()
        var savedParams: MutableList<SavedParam> = mutableListOf()
        var includeComments: Boolean = true
        var autoScan: Boolean = true
        var scanTests: Boolean = false
        var timeoutMs: Long = 30_000
        var insecureTls: Boolean = false
        var exportDir: String = ".passionApi/exports"
    }

    private val lock = Any()
    private val alarm = Alarm(Alarm.ThreadToUse.POOLED_THREAD, project)
    private var myState = State()
    private var loaded = false

    init {
        load()
    }

    private fun load() {
        synchronized(lock) {
            if (loaded) return
            loaded = true
            ProjectStorage.ensureRoot(project)
            val saved = ProjectStorage.readObject(project, "settings.json")
            if (saved != null) {
                SettingsCodec.apply(this, saved)
            } else {
                ProjectStorage.write(project, "settings.json", SettingsCodec.toJson(this))
            }
        }
    }

    fun data(): State {
        load()
        return myState
    }

    fun activeEnv(): Env {
        val state = data()
        val current = state.environments.firstOrNull { it.name == state.activeEnv }
        if (current != null) return current
        val first = state.environments.firstOrNull() ?: Env().also { state.environments.add(it) }
        state.activeEnv = first.name
        return first
    }

    /** 自动保存，避免每输入一个字就写一次磁盘。 */
    fun save() {
        load()
        alarm.cancelAllRequests()
        alarm.addRequest({ saveNow() }, 700)
    }

    fun saveNow() {
        synchronized(lock) {
            ProjectStorage.write(project, "settings.json", SettingsCodec.toJson(this))
        }
    }

    override fun dispose() {
        try {
            saveNow()
        } catch (_: Throwable) {
            // project is closing, ignore
        }
    }

    companion object {
        fun getInstance(project: Project): PassionApiSettings =
            project.getService(PassionApiSettings::class.java)
    }
}
