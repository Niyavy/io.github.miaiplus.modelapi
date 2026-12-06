package io.github.miaiplus

import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

/**
 * Configuration screen built on the real Miuix (Compose Multiplatform) library.
 *
 * Two constraints found the hard way on HyperOS 17 / LSPosed:
 *
 * 1. `CardDefaults.InsideMargin` is `PaddingValues(0.dp)` — every card needs explicit
 *    content padding or its children sit flush against the edge.
 * 2. Any miuix component that opens a popup (`Window/Overlay DropdownPreference`) throws
 *    "No NavigationEventDispatcher was provided via LocalNavigationEventDispatcherOwner",
 *    because `Scaffold`'s default `popupHost` builds `MiuixPopupHost` and that needs a
 *    Compose NavHost. Selectors therefore expand inline with `ArrowPreference` rows,
 *    which looks like a dropdown but never touches the popup machinery.
 */
class SettingsComposeActivity : ComponentActivity() {
    private lateinit var prefs: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Config.prefs(this)
        setContent {
            MiuixTheme(colors = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()) {
                SettingsScreen()
            }
        }
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    @Composable
    private fun SettingsScreen() {
        var enabled by remember { mutableStateOf(prefs.getBoolean("globalModel", false)) }
        var endpoint by remember { mutableStateOf(TextFieldValue(prefs.getString("endpoint", "").orEmpty())) }
        var apiKey by remember { mutableStateOf(TextFieldValue(prefs.getString("apiKey", "").orEmpty())) }
        var model by remember { mutableStateOf(TextFieldValue(prefs.getString("model", "").orEmpty())) }
        var api by remember { mutableStateOf(prefs.getString("api", "auto") ?: "auto") }
        var reasoning by remember { mutableStateOf(prefs.getString("reasoning", "default") ?: "default") }
        var choices by remember { mutableStateOf(listOf("default")) }
        var status by remember { mutableStateOf("") }

        var profiles by remember { mutableStateOf(ProfileStore.loadAll(prefs)) }
        var activeName by remember { mutableStateOf(ProfileStore.activeName(prefs)) }
        var profileName by remember { mutableStateOf(TextFieldValue(ProfileStore.activeName(prefs))) }

        var expanded by remember { mutableStateOf(Expanded.NONE) }
        var modelOptions by remember { mutableStateOf(listOf<String>()) }
        var showModelPicker by remember { mutableStateOf(false) }

        fun choicesFor(modelName: String, protocol: String): List<String> = try {
            ReasoningPolicy.choices(modelName, protocol)?.toList().orEmpty().ifEmpty { listOf("default") }
        } catch (unavailable: Throwable) {
            listOf("default")
        }

        fun resolveReasoning() {
            val modelName = model.text.trim()
            val available = choicesFor(modelName, api)
            choices = available
            val key = ReasoningPolicy.preferenceKey(endpoint.text.trim(), modelName, api)
            val stored = prefs.getString(key, reasoning).orEmpty()
            reasoning = if (available.contains(stored)) stored else "default"
        }

        fun save() {
            val address = endpoint.text.trim()
            val key = apiKey.text.trim()
            val modelName = model.text.trim()
            if (enabled) {
                if (address.isEmpty()) { toast("请填写服务地址"); return }
                if (modelName.isEmpty()) { toast("请填写模型名称"); return }
                try {
                    Config.validateEndpoint(address)
                } catch (invalid: Exception) {
                    toast("地址不合法：${invalid.message}")
                    return
                }
            }
            prefs.edit()
                .putBoolean("globalModel", enabled)
                .putString("endpoint", address)
                .putString("apiKey", key)
                .putString("model", modelName)
                .putString("api", api)
                .putString("reasoning", reasoning)
                .putString(ReasoningPolicy.preferenceKey(address, modelName, api), reasoning)
                .apply()
            resolveReasoning()
            status = "已保存，请重启小爱或热重载模块以生效。"
            toast("配置已保存")
        }

        fun applyPickedModel(picked: String) {
            model = TextFieldValue(picked)
            resolveReasoning()
            status = "已选择模型：$picked，记得点「保存配置」。"
        }

        fun fetchModels() {
            val address = endpoint.text.trim()
            if (address.isEmpty()) { toast("请先填写服务地址"); return }
            status = "正在获取模型列表…"
            val key = apiKey.text.trim()
            val protocol = api
            Thread {
                try {
                    val models = ModelClient.listModels(address, key, protocol)
                    runOnUiThread {
                        if (models.isEmpty()) {
                            status = "服务未返回任何模型。"
                            toast("服务未返回任何模型")
                            return@runOnUiThread
                        }
                        modelOptions = models.toList()
                        status = "获取到 ${models.size} 个模型，点击选择填入。"
                        showModelPicker = true
                    }
                } catch (failure: Exception) {
                    val message = failure.message ?: failure.toString()
                    runOnUiThread { status = "获取失败：$message" }
                }
            }.start()
        }

        fun activateProfile(index: Int) {
            val profile = profiles.getOrNull(index) ?: return
            ProfileStore.activate(prefs, profile)
            activeName = profile.name
            profileName = TextFieldValue(profile.name)
            enabled = profile.enabled
            endpoint = TextFieldValue(profile.endpoint)
            apiKey = TextFieldValue(profile.apiKey)
            model = TextFieldValue(profile.model)
            api = profile.api
            reasoning = profile.reasoning
            resolveReasoning()
            status = "已切换到配置「${profile.name}」。"
        }

        fun saveProfile() {
            val name = profileName.text.trim()
            if (name.isEmpty()) { toast("请填写配置名称"); return }
            val profile = ModelProfile(
                name = name,
                endpoint = endpoint.text.trim(),
                apiKey = apiKey.text.trim(),
                model = model.text.trim(),
                api = api,
                reasoning = reasoning,
                enabled = enabled,
            )
            profiles = ProfileStore.upsert(profiles, profile)
            ProfileStore.saveAll(prefs, profiles)
            ProfileStore.setActive(prefs, name)
            activeName = name
            status = "已保存配置「$name」，共 ${profiles.size} 个。"
            toast("已保存：$name")
        }

        fun deleteProfile() {
            if (activeName.isEmpty()) { toast("当前没有选中的配置"); return }
            val removed = activeName
            profiles = ProfileStore.remove(profiles, removed)
            ProfileStore.saveAll(prefs, profiles)
            ProfileStore.setActive(prefs, "")
            activeName = ""
            profileName = TextFieldValue("")
            status = "已删除配置「$removed」。"
            toast("已删除：$removed")
        }

        Scaffold(
            topBar = {
                TopAppBar(
                    title = getString(R.string.module_name),
                    subtitle = "外部模型 API",
                    largeTitle = getString(R.string.module_name),
                )
            },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
            ) {
                SmallTitle("配置档案")
                Card(insideMargin = CardPadding) {
                    ExpandableRow(
                        title = "选择配置",
                        summary = if (activeName.isEmpty()) "未选择" else activeName,
                        expanded = expanded == Expanded.PROFILE,
                        onToggle = {
                            expanded = if (expanded == Expanded.PROFILE) Expanded.NONE else Expanded.PROFILE
                        },
                        options = profiles.map { it.name },
                        selectedIndex = profiles.indexOfFirst { it.name == activeName },
                        onSelect = { index ->
                            activateProfile(index)
                            expanded = Expanded.NONE
                        },
                    )
                    Spacer(Modifier.height(10.dp))
                    TextField(
                        value = profileName,
                        onValueChange = { profileName = it },
                        label = "配置名称",
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    ) {
                        Button(onClick = { saveProfile() }) {
                            Text("保存为配置")
                        }
                        Button(
                            onClick = { deleteProfile() },
                            colors = ButtonDefaults.buttonColors(),
                        ) {
                            Text("删除配置")
                        }
                    }
                }

                SmallTitle("模型替换")
                Card(insideMargin = CardPadding) {
                    SwitchPreference(
                        checked = enabled,
                        onCheckedChange = { enabled = it },
                        title = "用外部模型替换小爱主模型",
                        summary = if (enabled) "请求将转发到你配置的服务" else "使用小爱官方模型",
                    )
                }

                SmallTitle("接口")
                Card(insideMargin = CardPadding) {
                    TextField(
                        value = endpoint,
                        onValueChange = { endpoint = it },
                        label = "服务地址",
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    Spacer(Modifier.height(10.dp))
                    TextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        label = "API 密钥",
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                    )
                    Spacer(Modifier.height(10.dp))
                    TextField(
                        value = model,
                        onValueChange = { model = it },
                        label = "模型名称",
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Button(onClick = { fetchModels() }) {
                            Text("获取模型")
                        }
                    }
                }

                SmallTitle("协议与档位")
                Card(insideMargin = CardPadding) {
                    ExpandableRow(
                        title = "模型协议",
                        summary = ReasoningPolicyProtocols.labelOf(api),
                        expanded = expanded == Expanded.PROTOCOL,
                        onToggle = {
                            expanded = if (expanded == Expanded.PROTOCOL) Expanded.NONE else Expanded.PROTOCOL
                        },
                        options = ReasoningPolicyProtocols.LABELS.toList(),
                        selectedIndex = ReasoningPolicyProtocols.VALUES.indexOf(api),
                        onSelect = { index ->
                            api = ReasoningPolicyProtocols.VALUES[index]
                            resolveReasoning()
                            expanded = Expanded.NONE
                        },
                    )
                    Spacer(Modifier.height(4.dp))
                    ExpandableRow(
                        title = "推理档位",
                        summary = reasoning,
                        expanded = expanded == Expanded.REASONING,
                        onToggle = {
                            expanded = if (expanded == Expanded.REASONING) Expanded.NONE else Expanded.REASONING
                        },
                        options = choices.ifEmpty { listOf("default") },
                        selectedIndex = choices.indexOf(reasoning),
                        onSelect = { index ->
                            reasoning = choices.getOrElse(index) { "default" }
                            expanded = Expanded.NONE
                        },
                    )
                }

                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Button(
                        onClick = { save() },
                        colors = ButtonDefaults.buttonColorsPrimary(),
                    ) {
                        Text("保存配置")
                    }
                }

                if (status.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Card(insideMargin = CardPadding) {
                        Text(status)
                    }
                }
                Spacer(Modifier.height(32.dp))
            }
        }

        if (showModelPicker) {
            ModelPickerDialog(
                options = modelOptions,
                selected = model.text.trim(),
                onSelect = { picked ->
                    showModelPicker = false
                    applyPickedModel(picked)
                },
                onDismiss = { showModelPicker = false },
            )
        }
    }
}

private enum class Expanded { NONE, PROFILE, PROTOCOL, REASONING }

/** Explicit content padding: CardDefaults.InsideMargin is 0.dp, which glues children to the edge. */
private val CardPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)

/**
 * Dropdown that expands in place.
 *
 * Miuix popup components need a Compose NavHost for LocalNavigationEventDispatcherOwner;
 * expanding inside the card gives the same interaction without that dependency.
 */
@Composable
private fun ExpandableRow(
    title: String,
    summary: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    ArrowPreference(
        title = title,
        summary = summary,
        onClick = onToggle,
    )
    if (!expanded) return
    options.forEachIndexed { index, option ->
        ArrowPreference(
            title = option,
            summary = if (index == selectedIndex) "当前选中" else null,
            modifier = Modifier.padding(start = 12.dp),
            onClick = { onSelect(index) },
        )
    }
}

/** Model list can hold dozens of entries, so it stays a scrollable Miuix card dialog. */
@Composable
private fun ModelPickerDialog(
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            cornerRadius = 24.dp,
            insideMargin = CardPadding,
        ) {
            Text("选择模型（${options.size}）")
            Spacer(Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .height(360.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                options.forEach { option ->
                    ArrowPreference(
                        title = option,
                        summary = if (option == selected) "当前选中" else null,
                        onClick = { onSelect(option) },
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            TextButton(
                text = "取消",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Protocol choices, kept inline so the Compose screen has no dependency on the old View screen. */
internal object ReasoningPolicyProtocols {
    val VALUES = listOf("auto", "chat", "responses", "anthropic")
    val LABELS = arrayOf("自动（推荐）", "Chat Completions", "Responses", "Anthropic Messages")

    fun labelOf(value: String): String {
        val index = VALUES.indexOf(value)
        return if (index >= 0) LABELS[index] else value
    }
}