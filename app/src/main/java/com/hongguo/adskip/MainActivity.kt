package com.hongguo.adskip

import android.content.Intent
import android.os.Build
import android.media.projection.MediaProjectionManager
import android.net.VpnService
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.ScrollView
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.OnBackPressedCallback
import androidx.core.view.isVisible
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.materialswitch.MaterialSwitch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.net.InetAddress

class MainActivity : AppCompatActivity() {

    // 重装/升级后「无障碍已开启但服务未生效」的自动重绑：每次打开界面最多尝试一次
    private var accessibilityFixTried = false

    // 广告拦截开关：系统 VPN 授权弹窗回来后继续开启
    private var switchAdBlock: MaterialSwitch? = null
    private var adBlockStatus: TextView? = null
    private var updatingAdBlockSwitch = false

    private val vpnConsentLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                Prefs.setAdBlockEnabled(this, true)
                AdBlockVpnService.start(this)
                verifyAdBlockStarted()
            } else {
                Prefs.setAdBlockEnabled(this, false)
                setAdBlockSwitch(false)
                Toast.makeText(this, R.string.adblock_consent_denied, Toast.LENGTH_LONG).show()
            }
        }

    // Android 11 以下的屏幕截图授权（MediaProjection，授权一次即可常驻）
    private val captureAuthLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK && result.data != null) {
                // Android 10+ 系统强制要求：先启动 mediaProjection 前台服务，再建立捕捉
                try {
                    ContextCompat.startForegroundService(
                        this, Intent(this, CaptureService::class.java)
                    )
                } catch (_: Exception) {
                }
                val data = result.data!!
                val resultCode = result.resultCode
                Handler(Looper.getMainLooper()).postDelayed({
                    val ok = ScreenCapture.start(this, resultCode, data)
                    AdSkipService.appendLogExternal(
                        "屏幕截图授权结果: " +
                                if (ok) "成功，已就绪" else "失败：" + (ScreenCapture.lastError ?: "未知原因")
                    )
                    Toast.makeText(
                        this,
                        if (ok) {
                            getString(R.string.capture_auth_ok)
                        } else {
                            getString(
                                R.string.capture_start_fail_fmt,
                                ScreenCapture.lastError ?: "未知原因"
                            )
                        },
                        Toast.LENGTH_LONG
                    ).show()
                    refreshCaptureButton(findViewById(R.id.btnCaptureAuth))
                }, 500)
            } else {
                AdSkipService.appendLogExternal("屏幕截图授权被取消（未确认系统弹窗）")
                Toast.makeText(this, R.string.capture_auth_cancel, Toast.LENGTH_LONG).show()
                refreshCaptureButton(findViewById(R.id.btnCaptureAuth))
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        setupNavigation(savedInstanceState)
        findViewById<TextView>(R.id.version).text =
            getString(R.string.version_label, BuildConfig.VERSION_NAME)
        if (BuildConfig.SERVER.isNotEmpty()) {
            setupAccount()
            findViewById<TextView>(R.id.feedbackDetail).text =
                getString(R.string.backend_detail, BuildConfig.SERVER)
            findViewById<TextView>(R.id.footer).text =
                getString(R.string.cloud_footer, BuildConfig.SERVER)
            if (savedInstanceState == null && intent.getBooleanExtra("auto_update", false)) {
                UpdateChecker.downloadLatest(this)
            }
        }

        val statusPill = findViewById<TextView>(R.id.statusPill)
        val stateText = findViewById<TextView>(R.id.stateText)
        val countText = findViewById<TextView>(R.id.countText)
        val primary = findViewById<Button>(R.id.btnPrimary)
        val shortcut = findViewById<MaterialButton>(R.id.btnShortcut)
        val btnTestSwipe = findViewById<Button>(R.id.btnTestSwipe)
        val btnResetTargets = findViewById<Button>(R.id.btnResetTargets)
        val switchAuto = findViewById<MaterialSwitch>(R.id.switchAuto)
        val switchFeedback = findViewById<MaterialSwitch>(R.id.switchFeedback)
        val switchVisualFallback = findViewById<MaterialSwitch>(R.id.switchVisualFallback)
        val btnCaptureAuth = findViewById<Button>(R.id.btnCaptureAuth)
        btnCaptureAuth.setOnClickListener {
            if (ScreenCapture.isReady) {
                // 已授权：当场测试截图
                Toast.makeText(this, "正在测试截图…", Toast.LENGTH_SHORT).show()
                Thread {
                    val bmp = ScreenCapture.captureLatest()
                    val err = ScreenCapture.lastError
                    runOnUiThread {
                        if (bmp != null) {
                            bmp.recycle()
                            Toast.makeText(this, R.string.capture_test_ok, Toast.LENGTH_LONG).show()
                        } else {
                            Toast.makeText(
                                this,
                                getString(R.string.capture_test_fail_fmt, err ?: "未知原因"),
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }.start()
            } else {
                launchCaptureAuth()
            }
        }
        refreshCaptureButton(btnCaptureAuth)

        setupTimings()
        val targetsText = findViewById<TextView>(R.id.targetsText)
        val logView = findViewById<TextView>(R.id.logView)
        val btnClearLog = findViewById<Button>(R.id.btnClearLog)
        val btnShareLog = findViewById<Button>(R.id.btnShareLog)

        fun renderService() {
            val up = AdSkipService.running.value
            val active = up && switchAuto.isChecked
            statusPill.setText(when {
                !up -> R.string.status_off
                !active -> R.string.status_paused
                else -> R.string.status_on
            })
            statusPill.setBackgroundResource(if (active) R.drawable.bg_pill_on else R.drawable.bg_pill_off)
            statusPill.setTextColor(getColor(if (active) R.color.mint else R.color.amber))
            btnTestSwipe.isEnabled = up
            primary.setText(when {
                !up -> R.string.btn_accessibility_off
                !active -> R.string.resume_auto
                else -> R.string.btn_open_target
            })
            shortcut.setText(if (up) R.string.btn_accessibility_on else R.string.btn_open_target)
            shortcut.setIconResource(if (up) R.drawable.ic_access else R.drawable.ic_play)
            stateText.text = when {
                !up -> getString(R.string.state_no_access)
                !active -> getString(R.string.state_paused)
                else -> when (AdSkipService.state.value) {
                    AdSkipService.State.MONITORING -> getString(R.string.state_monitoring)
                    AdSkipService.State.AD_FALLBACK -> getString(R.string.state_fallback)
                    AdSkipService.State.IDLE -> getString(R.string.state_idle)
                    AdSkipService.State.AD_COUNTDOWN -> {
                        val remaining = AdSkipService.countdownRemain.value
                        if (remaining < 0) getString(R.string.state_fallback)
                        else getString(R.string.state_countdown_fmt, remaining)
                    }
                }
            }
        }
        findViewById<Button>(R.id.btnHelp).setOnClickListener {
            MaterialAlertDialogBuilder(this)
                .setTitle(R.string.help_title)
                .setMessage(R.string.help_message)
                .setPositiveButton(android.R.string.ok, null)
                .show()
        }
        switchAuto.isChecked = Prefs.isAutoSwipeEnabled(this)
        switchAuto.setOnCheckedChangeListener { _, checked ->
            Prefs.setAutoSwipeEnabled(this, checked)
            renderService()
        }
        primary.setOnClickListener {
            when {
                !AdSkipService.running.value -> openAccessibility()
                !switchAuto.isChecked -> switchAuto.isChecked = true
                else -> openTargetApp()
            }
        }
        shortcut.setOnClickListener {
            if (AdSkipService.running.value) openAccessibility() else openTargetApp()
        }

        switchFeedback.isChecked = Prefs.isFeedbackButtonEnabled(this)
        switchFeedback.setOnCheckedChangeListener { _, checked ->
            Prefs.setFeedbackButtonEnabled(this, checked)
        }

        switchVisualFallback.isChecked = Prefs.isVisualAdFallbackEnabled(this)
        switchVisualFallback.setOnCheckedChangeListener { _, checked ->
            Prefs.setVisualAdFallbackEnabled(this, checked)
        }

        // ---- 广告请求拦截（本地 VPN + DNS 过滤）----
        val switchAdBlockView = findViewById<MaterialSwitch>(R.id.switchAdBlock)
        val adBlockStatusView = findViewById<TextView>(R.id.adBlockStatus)
        findViewById<View>(R.id.rowAuto).setOnClickListener { switchAuto.performClick() }
        findViewById<View>(R.id.rowBlock).setOnClickListener { switchAdBlockView.performClick() }
        switchAdBlock = switchAdBlockView
        adBlockStatus = adBlockStatusView
        updatingAdBlockSwitch = true
        switchAdBlockView.isChecked = Prefs.isAdBlockEnabled(this)
        updatingAdBlockSwitch = false
        switchAdBlockView.setOnCheckedChangeListener { _, checked ->
            if (updatingAdBlockSwitch) return@setOnCheckedChangeListener
            if (checked) enableAdBlock() else disableAdBlock()
        }
        findViewById<Button>(R.id.btnAdBlockTest).setOnClickListener { testAdBlock() }
        findViewById<Button>(R.id.btnAdBlockDomains).setOnClickListener {
            showAdBlockDomainsDialog()
        }

        // 一键截图上报缺陷：与红果内悬浮反馈点同一流程，界面里随时可触发
        findViewById<Button>(R.id.btnQuickReport).setOnClickListener {
            when {
                AdSkipService.requestFeedback() ->
                    Toast.makeText(this, R.string.quick_report_started, Toast.LENGTH_SHORT).show()
                AdSkipService.running.value != true ->
                    Toast.makeText(this, R.string.quick_report_no_service, Toast.LENGTH_LONG).show()
                else ->
                    Toast.makeText(this, R.string.quick_report_busy, Toast.LENGTH_SHORT).show()
            }
        }

        refreshTargetsText(targetsText)
        btnResetTargets.setOnClickListener {
            Prefs.setTargetPackages(this, Prefs.DEFAULT_TARGETS)
            refreshTargetsText(targetsText)
            Toast.makeText(this, R.string.targets_literal, Toast.LENGTH_SHORT).show()
        }

        btnTestSwipe.setOnClickListener {
            if (!AdSkipService.requestTestSwipe()) {
                Toast.makeText(this, R.string.toast_service_not_running, Toast.LENGTH_SHORT).show()
            }
        }
        btnClearLog.setOnClickListener { AdSkipService.clearLogs() }
        btnShareLog.setOnClickListener {
            val text = AdSkipService.logs.value.joinToString("\n")
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, getString(R.string.log_share_title))
                putExtra(Intent.EXTRA_TEXT, text.ifEmpty { getString(R.string.log_empty) })
            }
            startActivity(Intent.createChooser(send, getString(R.string.btn_share_log)))
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    combine(AdSkipService.running, AdSkipService.state, AdSkipService.countdownRemain) { _, _, _ ->
                        Unit
                    }.collect { renderService() }
                }
                launch {
                    AdSkipService.skipCount.collect {
                        val savedCount = if (AdSkipService.running.value) it else Prefs.getSkipCount(this@MainActivity)
                        countText.text = getString(R.string.count_text, savedCount)
                        countText.textSize = when (savedCount.toString().length) {
                            in 1..3 -> 54f
                            in 4..5 -> 34f
                            else -> 23f
                        }
                    }
                }
                launch {
                    AdSkipService.logs.collect { list ->
                        logView.text = list.takeLast(14).reversed().joinToString("\n")
                            .ifEmpty { getString(R.string.log_empty) }
                        btnClearLog.isEnabled = list.isNotEmpty()
                        btnShareLog.isEnabled = list.isNotEmpty()
                    }
                }
                launch {
                    AdBlockState.running.collect { running ->
                        if (!running && !Prefs.isAdBlockEnabled(this@MainActivity)) setAdBlockSwitch(false)
                        renderAdBlockStatus()
                    }
                }
                launch { AdBlockState.blockedCount.collect { renderAdBlockStatus() } }
                launch { AdBlockState.recent.collect { renderAdBlockStatus() } }
            }
        }
    }

    private fun setupNavigation(saved: Bundle?) {
        val column = findViewById<View>(R.id.contentColumn)
        val maxWidth = (620 * resources.displayMetrics.density).toInt()
        if (resources.displayMetrics.widthPixels > maxWidth) column.layoutParams.width = maxWidth
        val navigation = findViewById<BottomNavigationView>(R.id.navigation)
        val titles = mapOf(
            R.id.navHome to R.string.app_name,
            R.id.navRules to R.string.section_settings,
            R.id.navTools to R.string.nav_tools
        )
        val pages = mapOf(
            R.id.navHome to findViewById<ScrollView>(R.id.pageHome),
            R.id.navRules to findViewById<ScrollView>(R.id.pageRules),
            R.id.navTools to findViewById<ScrollView>(R.id.pageTools)
        )
        val backToHome = object : OnBackPressedCallback(false) {
            override fun handleOnBackPressed() {
                navigation.selectedItemId = R.id.navHome
            }
        }
        onBackPressedDispatcher.addCallback(this, backToHome)
        fun select(id: Int) {
            findViewById<TextView>(R.id.pageTitle).setText(titles.getValue(id))
            pages.forEach { (key, page) -> page.isVisible = key == id }
            backToHome.isEnabled = id != R.id.navHome
        }
        navigation.setOnItemSelectedListener {
            select(it.itemId)
            true
        }
        navigation.setOnItemReselectedListener { pages.getValue(it.itemId).smoothScrollTo(0, 0) }
        val start = saved?.getInt("selectedPage", R.id.navHome) ?: R.id.navHome
        if (navigation.selectedItemId == start) select(start) else navigation.selectedItemId = start
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("selectedPage", findViewById<BottomNavigationView>(R.id.navigation).selectedItemId)
        super.onSaveInstanceState(outState)
    }

    private fun openAccessibility() {
        Toast.makeText(this, R.string.status_check, Toast.LENGTH_LONG).show()
        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    private fun setupTimings() {
        // One step per selectable value, also for keyboard and accessibility actions.
        fun bind(barId: Int, labelId: Int, initial: Int, label: (Int) -> String, save: (Int) -> Unit) {
            val bar = findViewById<SeekBar>(barId)
            val value = findViewById<TextView>(labelId)
            bar.progress = initial
            value.text = label(bar.progress)
            bar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar, progress: Int, fromUser: Boolean) {
                    value.text = label(progress)
                    if (fromUser) save(progress)
                }
                override fun onStartTrackingTouch(bar: SeekBar) = Unit
                override fun onStopTrackingTouch(bar: SeekBar) = Unit
            })
        }
        bind(R.id.delayBar, R.id.delayLabel, Prefs.getExtraDelayMs(this) / 50,
            { getString(R.string.delay_value, it * 50) }, { Prefs.setExtraDelayMs(this, it * 50) })
        bind(R.id.fallbackBar, R.id.fallbackLabel, Prefs.getFallbackWaitMs(this) / 1000 - 1,
            { getString(R.string.fallback_value, it + 1) }, { Prefs.setFallbackWaitMs(this, (it + 1) * 1000) })
    }

    private fun setupAccount() {
        findViewById<View>(R.id.cardAccount).isVisible = true
        findViewById<Button>(R.id.btnCheckUpdate).setOnClickListener { UpdateChecker.check(this, silent = false) }
        // ---- 账号（可选）：注册/登录后反馈自动关联邮箱，不注册不影响使用 ----
        val editAccEmail = findViewById<EditText>(R.id.editAccEmail)
        val editAccPass = findViewById<EditText>(R.id.editAccPass)
        val editAccCode = findViewById<EditText>(R.id.editAccCode)
        val btnSendCode = findViewById<Button>(R.id.btnSendCode)
        val btnAccLogin = findViewById<Button>(R.id.btnAccLogin)
        val btnAccLogout = findViewById<Button>(R.id.btnAccLogout)
        val textAccStatus = findViewById<TextView>(R.id.textAccStatus)
        val boxAccForm = findViewById<LinearLayout>(R.id.boxAccForm)
        val cardLogs = findViewById<View>(R.id.cardLogs)

        fun refreshAccountUi() {
            val email = Prefs.getAuthEmail(this)
            val isAdmin = Prefs.getAuthRole(this) == "admin"
            if (email.isNotBlank()) {
                textAccStatus.text = if (isAdmin) {
                    getString(R.string.account_logged_admin_fmt, email)
                } else {
                    getString(R.string.account_logged_fmt, email)
                }
                boxAccForm.visibility = View.GONE
                btnAccLogout.visibility = View.VISIBLE
            } else {
                textAccStatus.setText(R.string.account_hint)
                boxAccForm.visibility = View.VISIBLE
                btnAccLogout.visibility = View.GONE
            }
            cardLogs.isVisible = isAdmin
        }
        refreshAccountUi()

        // 已登录时后台刷新角色：服务端角色变更（如被提升为管理员）后下次打开即生效
        if (Prefs.getAuthToken(this).isNotBlank()) {
            Thread {
                val me = AccountApi.me(this)
                if (me != null) {
                    Prefs.setAuthRole(this, me.role)
                    runOnUiThread { refreshAccountUi() }
                }
            }.start()
        }

        // ---- 登录 / 注册：两种模式分开，各自独立的按钮与字段 ----
        val toggleAccMode = findViewById<com.google.android.material.button.MaterialButtonToggleGroup>(R.id.toggleAccMode)
        fun isRegisterMode() = toggleAccMode.checkedButtonId == R.id.btnModeReg
        fun applyAccMode() {
            val reg = isRegisterMode()
            editAccCode.visibility = if (reg) View.VISIBLE else View.GONE
            btnSendCode.visibility = if (reg) View.VISIBLE else View.GONE
            btnAccLogin.text = getString(if (reg) R.string.account_mode_reg else R.string.account_mode_login)
        }
        toggleAccMode.addOnButtonCheckedListener { _, _, _ -> applyAccMode() }
        applyAccMode()

        btnSendCode.setOnClickListener {
            val email = editAccEmail.text.toString().trim()
            if (email.isBlank()) {
                Toast.makeText(this, R.string.account_need_email, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            btnSendCode.isEnabled = false
            Thread {
                val r = AccountApi.sendCode(this, email)
                runOnUiThread {
                    btnSendCode.isEnabled = true
                    if (r.ok) {
                        Toast.makeText(this, R.string.account_code_sent, Toast.LENGTH_LONG).show()
                    } else {
                        val hint = if (r.error == "smtp_not_configured") {
                            getString(R.string.account_smtp_missing_short)
                        } else r.error
                        Toast.makeText(this, getString(R.string.account_fail_fmt, hint), Toast.LENGTH_LONG).show()
                    }
                }
            }.start()
        }

        btnAccLogin.setOnClickListener {
            val email = editAccEmail.text.toString().trim()
            val pass = editAccPass.text.toString()
            if (email.isBlank() || pass.isBlank()) {
                Toast.makeText(this, R.string.account_need_email_pass, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val registerMode = isRegisterMode()
            if (registerMode && editAccCode.text.toString().trim().isBlank()) {
                Toast.makeText(this, R.string.account_need_fill, Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }
            val verificationCode = editAccCode.text.toString().trim()
            btnAccLogin.isEnabled = false
            Thread {
                val result = if (registerMode) {
                    AccountApi.register(this, email, pass, verificationCode)
                } else {
                    AccountApi.login(this, email, pass)
                }
                runOnUiThread {
                    btnAccLogin.isEnabled = true
                    when {
                        result.ok && result.token != null -> {
                            Prefs.setAuth(this, email, result.token, result.role ?: "user")
                            refreshAccountUi()
                            Toast.makeText(
                                this,
                                if (registerMode) R.string.account_reg_ok else R.string.account_login_ok,
                                Toast.LENGTH_LONG
                            ).show()
                        }
                        // 登录模式：账号不存在或密码错误
                        result.error == "invalid" ->
                            Toast.makeText(this, R.string.account_login_fail_hint, Toast.LENGTH_LONG).show()
                        // 注册模式：邮箱已被注册
                        result.error == "email_taken" ->
                            Toast.makeText(this, R.string.account_email_taken_hint, Toast.LENGTH_LONG).show()
                        result.error == "bad_code" -> {
                            // 输错后清空，提示只认最新一封邮件里的 6 位数字
                            editAccCode.setText("")
                            val msg = if (result.remaining in 1..99) {
                                getString(R.string.account_bad_code_fmt, result.remaining)
                            } else {
                                getString(R.string.account_bad_code)
                            }
                            Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
                        }
                        result.error == "smtp_not_configured" ->
                            Toast.makeText(this, R.string.account_smtp_missing, Toast.LENGTH_LONG).show()
                        result.error == "disabled" ->
                            Toast.makeText(this, getString(R.string.account_fail_fmt, getString(R.string.account_disabled)), Toast.LENGTH_LONG).show()
                        else ->
                            Toast.makeText(this, getString(R.string.account_fail_fmt, result.error), Toast.LENGTH_LONG).show()
                    }
                }
            }.start()
        }

        btnAccLogout.setOnClickListener {
            Prefs.clearAuth(this)
            refreshAccountUi()
            Toast.makeText(this, R.string.account_logout_ok, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onResume() {
        super.onResume()
        refreshTargetsText(findViewById(R.id.targetsText))
        refreshCaptureButton(findViewById(R.id.btnCaptureAuth))
        checkAccessibilityAlive()
        // 广告拦截：从通知栏停止后同步开关；服务被系统回收则静默重启（已授权时）
        updatingAdBlockSwitch = true
        switchAdBlock?.isChecked = Prefs.isAdBlockEnabled(this)
        updatingAdBlockSwitch = false
        if (!AdBlockState.running.value) AdBlockState.load(this)
        renderAdBlockStatus()
        if (Prefs.isAdBlockEnabled(this) && !AdBlockState.running.value &&
            VpnService.prepare(this) == null
        ) {
            AdBlockVpnService.start(this)
        }
        if (BuildConfig.SERVER.isEmpty()) return
        // 静默检查更新：发现新版本时不再弹窗，只把按钮文案改为「发现新版本…（点此更新）」
        UpdateChecker.check(this, silent = true) { version ->
            findViewById<Button>(R.id.btnCheckUpdate).text =
                getString(R.string.update_available_fmt, version)
        }
    }

    /**
     * 重装/升级后的常见故障：无障碍设置里显示「已开启」，但系统没有把服务重新绑定，
     * 表现为一切识别停摆而用户毫无察觉。这里先尝试「组件开关」触发系统重连
     * （不少 ROM 升级后不会自动重绑），4 秒后复查，仍不生效则提示手动开关一次。
     */
    private fun checkAccessibilityAlive() {
        val enabled = Settings.Secure.getString(
            contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        )?.contains(packageName) == true
        if (!enabled || AdSkipService.running.value) return
        if (accessibilityFixTried) return
        accessibilityFixTried = true
        AdSkipService.appendLogExternal("检测到无障碍已开启但服务未生效，尝试自动重绑…")
        val comp = android.content.ComponentName(this, AdSkipService::class.java)
        val pm = packageManager
        runCatching {
            pm.setComponentEnabledSetting(
                comp,
                android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                android.content.pm.PackageManager.DONT_KILL_APP
            )
            Handler(Looper.getMainLooper()).postDelayed({
                runCatching {
                    pm.setComponentEnabledSetting(
                        comp,
                        android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                        android.content.pm.PackageManager.DONT_KILL_APP
                    )
                }
            }, 250L)
        }
        Handler(Looper.getMainLooper()).postDelayed({
            val stillEnabled = Settings.Secure.getString(
                contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            )?.contains(packageName) == true
            if (stillEnabled && !AdSkipService.running.value) {
                AdSkipService.appendLogExternal("自动重绑未生效：请点「无障碍」按钮，把开关关掉再打开一次")
                Toast.makeText(this, R.string.a11y_rebind_failed_hint, Toast.LENGTH_LONG).show()
            }
        }, 5000L)
    }

    private fun launchCaptureAuth() {
        val mgr = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        captureAuthLauncher.launch(mgr.createScreenCaptureIntent())
    }

    private fun refreshCaptureButton(btn: Button) {
        btn.isVisible = ScreenCapture.needed()
        if (!btn.isVisible) return
        btn.text = getString(
            if (ScreenCapture.isReady) R.string.capture_ready_test else R.string.btn_capture_auth
        )
    }

    private fun refreshTargetsText(tv: TextView) {
        val names = Prefs.getTargetPackages(this).sorted().joinToString("、") { friendlyAppName(it) }
        tv.text = getString(R.string.targets_value, names)
    }

    /** 监测应用的友好名称（界面展示用；未知包名原样显示） */
    private fun friendlyAppName(pkg: String): String = when (pkg) {
        Prefs.DEFAULT_TARGET -> "红果短剧"
        Prefs.TARGET_MANJU -> "红果免费漫剧"
        else -> pkg
    }

    private fun openTargetApp() {
        // 优先红果短剧，其次红果免费漫剧；监测列表可能含历史遗留项，绝不能取"第一个"
        val targets = linkedSetOf(Prefs.DEFAULT_TARGET, Prefs.TARGET_MANJU).apply {
            addAll(Prefs.getTargetPackages(this@MainActivity))
        }
        for (pkg in targets) {
            if (launchPackage(pkg)) return
        }
        Toast.makeText(
            this,
            getString(R.string.no_target),
            Toast.LENGTH_LONG
        ).show()
    }

    /**
     * 双保险拉起：
     * ① 标准入口（getLaunchIntentForPackage）；
     * ② 失败则用"显式包名直启"（不依赖包可见性查询，绕过部分新系统的限制）。
     */
    private fun launchPackage(pkg: String): Boolean {
        try {
            packageManager.getLaunchIntentForPackage(pkg)?.let {
                startActivity(it)
                return true
            }
        } catch (_: Exception) {
        }
        return try {
            startActivity(
                Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                    setPackage(pkg)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
            true
        } catch (_: Exception) {
            false
        }
    }

    // ------------------------------------------------------------ 广告请求拦截

    private fun setAdBlockSwitch(on: Boolean) {
        updatingAdBlockSwitch = true
        switchAdBlock?.isChecked = on
        updatingAdBlockSwitch = false
    }

    private fun renderAdBlockStatus() {
        val tv = adBlockStatus ?: return
        val active = Prefs.isAdBlockEnabled(this) && AdBlockState.running.value
        findViewById<TextView>(R.id.adBlockDetail).text = if (active) {
            getString(R.string.block_count, AdBlockState.blockedCount.value)
        } else getString(R.string.block_detail)
        tv.text = when {
            !Prefs.isAdBlockEnabled(this) || !AdBlockState.running.value ->
                getString(R.string.adblock_status_off)
            AdBlockState.recent.value.isEmpty() ->
                getString(R.string.adblock_status_on_none)
            else -> getString(
                R.string.adblock_status_on_fmt,
                AdBlockState.blockedCount.value,
                AdBlockState.recent.value.first()
            )
        }
    }

    /** 打开开关：先申请系统 VPN 授权，授权通过后启动本地过滤服务 */
    private fun enableAdBlock() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        } else {
            prepareVpn()
        }
    }

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { prepareVpn() }

    private fun prepareVpn() {
        val prep = try {
            VpnService.prepare(this)
        } catch (_: Exception) {
            null
        }
        if (prep != null) {
            try {
                vpnConsentLauncher.launch(prep)
            } catch (_: Exception) {
                Prefs.setAdBlockEnabled(this, false)
                setAdBlockSwitch(false)
                Toast.makeText(this, R.string.adblock_start_fail, Toast.LENGTH_LONG).show()
            }
        } else {
            Prefs.setAdBlockEnabled(this, true)
            AdBlockVpnService.start(this)
            AdBlockState.load(this)
            renderAdBlockStatus()
            verifyAdBlockStarted()
        }
    }

    private fun disableAdBlock() {
        Prefs.setAdBlockEnabled(this, false)
        AdBlockVpnService.stop(this)
        renderAdBlockStatus()
    }

    /** 启动后 3 秒自检：VPN 没建立成功（被其他 VPN 占用/系统拒绝）就把开关恢复 */
    private fun verifyAdBlockStarted() {
        Handler(Looper.getMainLooper()).postDelayed({
            if (!AdBlockState.running.value) {
                Prefs.setAdBlockEnabled(this, false)
                setAdBlockSwitch(false)
                renderAdBlockStatus()
                Toast.makeText(this, R.string.adblock_start_fail, Toast.LENGTH_LONG).show()
            } else {
                renderAdBlockStatus()
            }
        }, 3000)
    }

    /** 测试：广告域名应解析失败、内容域名应正常解析 */
    private fun testAdBlock() {
        if (!AdBlockState.running.value) {
            Toast.makeText(this, R.string.adblock_test_not_running, Toast.LENGTH_LONG).show()
            return
        }
        Toast.makeText(this, R.string.adblock_test_running, Toast.LENGTH_SHORT).show()
        Thread {
            val probe = "probe-${System.currentTimeMillis()}.ad.zijieapi.com"
            val adBlocked = try {
                val addrs = InetAddress.getAllByName(probe)
                addrs.isEmpty() || addrs.all { it.isAnyLocalAddress }
            } catch (_: Exception) {
                true // NXDOMAIN 也说明拦截生效
            }
            val contentOk = try {
                val addrs = InetAddress.getAllByName("api.fqnovel.com")
                addrs.isNotEmpty() && addrs.none { it.isAnyLocalAddress }
            } catch (_: Exception) {
                false
            }
            runOnUiThread {
                val msg = when {
                    !adBlocked -> getString(R.string.adblock_test_fail, "广告域名仍可解析")
                    !contentOk -> getString(R.string.adblock_test_content_fail)
                    else -> getString(R.string.adblock_test_ok)
                }
                Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
            }
        }.start()
    }

    /** 自定义拦截名单 + 清零统计 */
    private fun showAdBlockDomainsDialog() {
        val density = resources.displayMetrics.density
        val et = EditText(this).apply {
            setText(Prefs.getCustomAdDomains(this@MainActivity).sorted().joinToString("\n"))
            hint = getString(R.string.adblock_domains_hint)
            minLines = 4
            maxLines = 10
        }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                (20 * density).toInt(),
                (8 * density).toInt(),
                (20 * density).toInt(),
                0
            )
            addView(et)
        }
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.adblock_domains_title)
            .setMessage(
                getString(R.string.adblock_domains_builtin_fmt, AdDomains.BUILT_IN.size)
            )
            .setView(box)
            .setPositiveButton(R.string.btn_save) { _, _ ->
                val list = et.text.toString()
                    .split('\n', ',', '，', ';', '；')
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .toSet()
                Prefs.setCustomAdDomains(this, list)
                AdBlockVpnService.reloadCustomDomains(this)
                Toast.makeText(this, R.string.toast_saved, Toast.LENGTH_SHORT).show()
            }
            .setNeutralButton(R.string.adblock_reset_count) { _, _ ->
                AdBlockState.reset(this)
                renderAdBlockStatus()
                Toast.makeText(this, R.string.adblock_count_reset_done, Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }
}
