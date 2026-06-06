package io.github.mobdev

import android.content.res.Configuration
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.os.bundleOf
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.fragment.app.FragmentContainerView
import androidx.fragment.app.commit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.navOptions
import io.github.mobdev.chats.ChatsFragment
import io.github.mobdev.image.ImageFragment
import io.github.mobdev.messages.MessagesFragment
import io.github.mobdev.session.SessionEvent
import io.github.mobdev.session.SessionViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * одна activity на всё приложение:
 * - портрет: Navigation (login - chats - messages) + overlay для картинки
 * - ландшафт: слева чаты, справа сообщения или "выберите чат"
 */
class MainActivity : AppCompatActivity() {

    private val sessionViewModel: SessionViewModel by viewModels()
    private var navController: NavController? = null
    private var lastLandscapeChannel: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, true)
        setContentView(R.layout.activity_main)
        bringContentToFront()

        if (isLandscape()) {
            setupLandscape()
        } else {
            setupPortrait()
        }

        setupBackPressed()
        observeSession()

        if (savedInstanceState != null) {
            restoreUiFromSession()
        } else if (!sessionViewModel.state.value.isLoggedIn) {
            sessionViewModel.tryAutoLogin()
        }
    }

    // true, если сейчас горизонтальная ориентация
    private fun isLandscape(): Boolean =
        resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    // подключает Navigation Component для портрета
    private fun setupPortrait() {
        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        navController = navHostFragment.navController
    }

    // слева список чатов, справа - сообщения или заглушка
    private fun setupLandscape() {
        if (supportFragmentManager.findFragmentById(R.id.chats_container) == null) {
            supportFragmentManager.commit {
                replace(R.id.chats_container, ChatsFragment())
            }
        }
        updateLandscapeDetail()
    }

    /** реакция на вход/выход и на открытие картинки / смену канала */
    private fun observeSession() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    sessionViewModel.events.collect { event ->
                        when (event) {
                            SessionEvent.NavigateToChats -> onLoggedIn()
                            SessionEvent.NavigateToLogin -> onLoggedOut()
                            else -> Unit
                        }
                    }
                }
                launch {
                    sessionViewModel.state
                        .map { it.fullscreenImagePath }
                        .distinctUntilChanged()
                        .collect { path ->
                            if (path != null) {
                                showImageOverlay(path)
                            } else {
                                hideImageOverlay()
                            }
                        }
                }
                launch {
                    sessionViewModel.state
                        .map { it.selectedChannel }
                        .distinctUntilChanged()
                        .collect {
                            if (isLandscape()) {
                                updateLandscapeDetail()
                            }
                        }
                }
            }
        }
    }

    // после поворота или пересоздания activity восстанавливает экран из ViewModel
    private fun restoreUiFromSession() {
        val state = sessionViewModel.state.value
        if (state.isLoggedIn) {
            onLoggedIn()
        } else {
            onLoggedOut()
        }
        state.fullscreenImagePath?.let { showImageOverlay(it) }
    }

    // переход на чаты или открытый канал после успешного входа
    private fun onLoggedIn() {
        if (isLandscape()) {
            updateLandscapeDetail()
        } else {
            val nav = navController ?: return
            val channel = sessionViewModel.state.value.selectedChannel
            if (channel != null) {
                nav.navigate(
                    R.id.messagesFragment,
                    bundleOf("channel" to channel),
                    navOptions {
                        popUpTo(R.id.loginFragment) { inclusive = true }
                    },
                )
            } else {
                nav.navigate(
                    R.id.chatsFragment,
                    null,
                    navOptions {
                        popUpTo(R.id.loginFragment) { inclusive = true }
                    },
                )
            }
        }
    }

    // возврат на экран логина
    private fun onLoggedOut() {
        hideImageOverlay()
        if (isLandscape()) {
            sessionViewModel.clearSelectedChannel()
            updateLandscapeDetail()
        } else {
            val nav = navController ?: return
            nav.navigate(
                R.id.loginFragment,
                null,
                navOptions {
                    popUpTo(nav.graph.startDestinationId) { inclusive = true }
                    launchSingleTop = true
                },
            )
        }
    }

    // вызывается из ChatsFragment при клике по каналу
    fun onChannelSelected(channel: String) {
        if (isLandscape()) {
            updateLandscapeDetail()
        } else {
            navController?.navigate(
                R.id.messagesFragment,
                bundleOf("channel" to channel),
            )
        }
    }

    // кнопка «к чатам» в портрете - закрывает экран сообщений
    fun navigateToChatsPortrait() {
        sessionViewModel.clearSelectedChannel()
        navController?.popBackStack(R.id.chatsFragment, false)
    }

    // показывает MessagesFragment справа или текст «выберите чат»
    private fun updateLandscapeDetail() {
        val placeholder = findViewById<View>(R.id.select_chat_placeholder) ?: return
        val messagesContainer = findViewById<FragmentContainerView>(R.id.messages_container) ?: return
        val channel = sessionViewModel.state.value.selectedChannel
        if (channel == null) {
            placeholder.isVisible = true
            messagesContainer.isVisible = false
            lastLandscapeChannel = null
            val existing = supportFragmentManager.findFragmentById(R.id.messages_container)
            if (existing != null) {
                supportFragmentManager.commit { remove(existing) }
            }
        } else {
            placeholder.isVisible = false
            messagesContainer.isVisible = true
            if (channel != lastLandscapeChannel) {
                supportFragmentManager.commit {
                    replace(R.id.messages_container, MessagesFragment.newInstance(channel))
                }
                lastLandscapeChannel = channel
            }
        }
    }

    // полноэкранная картинка поверх всего (отдельный FragmentContainerView)
    fun showImageOverlay(path: String) {
        val overlay = findViewById<View>(R.id.image_overlay) ?: return
        val tag = "image_overlay"
        val existing = supportFragmentManager.findFragmentByTag(tag)
        if (existing == null) {
            supportFragmentManager.commit {
                replace(R.id.image_overlay, ImageFragment.newInstance(path), tag)
            }
        }
        overlay.visibility = View.VISIBLE
        overlay.isClickable = true
        overlay.isFocusable = true
        overlay.bringToFront()
        applyWindowInsetsToOverlay(overlay)
    }

    // убирает overlay, чтобы снова работали кнопки под ним
    fun hideImageOverlay() {
        val overlay = findViewById<View>(R.id.image_overlay) ?: return
        val fragment = supportFragmentManager.findFragmentById(R.id.image_overlay)
        if (fragment != null) {
            supportFragmentManager.commit { remove(fragment) }
        }
        overlay.visibility = View.GONE
        overlay.isClickable = false
        overlay.isFocusable = false
        bringContentToFront()
    }

    /** когда картинка скрыта, overlay не должен перехватывать нажатия по кнопкам снизу */
    private fun bringContentToFront() {
        findViewById<View>(R.id.nav_host_fragment)?.bringToFront()
        findViewById<View>(R.id.main_content)?.bringToFront()
    }

    // отступы под статус-бар для кнопки «закрыть» на картинке
    private fun applyWindowInsetsToOverlay(overlay: View) {
        ViewCompat.setOnApplyWindowInsetsListener(overlay) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        ViewCompat.requestApplyInsets(overlay)
    }

    // логика системной кнопки «назад» по ТЗ (картинка → чат → выход)
    private fun setupBackPressed() {
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    when {
                        sessionViewModel.state.value.fullscreenImagePath != null -> {
                            sessionViewModel.closeImage()
                            hideImageOverlay()
                        }
                        isLandscape() && sessionViewModel.state.value.selectedChannel != null -> {
                            sessionViewModel.clearSelectedChannel()
                            updateLandscapeDetail()
                        }
                        !isLandscape() && navController?.currentDestination?.id == R.id.messagesFragment -> {
                            sessionViewModel.clearSelectedChannel()
                            navigateToChatsPortrait()
                        }
                        else -> finish()
                    }
                }
            },
        )
    }
}
