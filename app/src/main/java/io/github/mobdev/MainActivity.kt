package io.github.mobdev

import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.fragment.app.commit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import io.github.mobdev.databinding.ActivityMainBinding
import io.github.mobdev.ui.AppScreen
import io.github.mobdev.ui.MainViewModel
import io.github.mobdev.ui.chats.ChatsFragment
import io.github.mobdev.ui.image.ImageFragment
import io.github.mobdev.ui.login.LoginFragment
import io.github.mobdev.ui.messages.MessagesFragment
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val mainViewModel: MainViewModel by viewModels()
    private val isTwoPane: Boolean by lazy { resources.getBoolean(R.bool.is_two_pane) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupBackNavigation()
        observeUiState()
    }

    private fun observeUiState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                mainViewModel.uiState.collect { state ->
                    render(state.screen, state.isLoggedIn)
                }
            }
        }
    }

    private fun render(screen: AppScreen, isLoggedIn: Boolean) {
        if (isTwoPane) {
            renderTwoPane(screen, isLoggedIn)
        } else {
            renderSinglePane(screen, isLoggedIn)
        }
    }

    private fun renderSinglePane(screen: AppScreen, isLoggedIn: Boolean) {
        val containerId = binding.singleContainer.id
        when (screen) {
            is AppScreen.Login -> {
                replaceIfNeeded(containerId, LoginFragment.TAG) {
                    LoginFragment.newInstance()
                }
            }
            is AppScreen.Chats -> {
                if (!isLoggedIn) {
                    replaceIfNeeded(containerId, LoginFragment.TAG) {
                        LoginFragment.newInstance()
                    }
                } else {
                    replaceIfNeeded(containerId, ChatsFragment.TAG) {
                        ChatsFragment.newInstance()
                    }
                }
            }
            is AppScreen.Messages -> {
                replaceIfNeeded(containerId, messagesTag(screen.channel)) {
                    MessagesFragment.newInstance(screen.channel)
                }
            }
            is AppScreen.Image -> {
                replaceIfNeeded(containerId, imageTag(screen.link)) {
                    ImageFragment.newInstance(screen.channel, screen.link)
                }
            }
        }
    }

    private fun renderTwoPane(screen: AppScreen, isLoggedIn: Boolean) {
        val chatsContainer = binding.chatsContainer ?: return
        val detailContainer = binding.detailContainer ?: return
        val detailFragmentContainer = binding.detailFragmentContainer ?: return
        val selectChatHint = binding.selectChatHint ?: return
        val twoPaneRoot = binding.twoPaneRoot ?: return

        if (!isLoggedIn || screen is AppScreen.Login) {
            twoPaneRoot.visibility = View.GONE
            binding.singleContainer.visibility = View.VISIBLE
            replaceIfNeeded(binding.singleContainer.id, LoginFragment.TAG) {
                LoginFragment.newInstance()
            }
            return
        }

        binding.singleContainer.visibility = View.GONE
        twoPaneRoot.visibility = View.VISIBLE
        chatsContainer.visibility = View.VISIBLE
        detailContainer.visibility = View.VISIBLE

        replaceIfNeeded(chatsContainer.id, ChatsFragment.TAG) {
            ChatsFragment.newInstance()
        }

        val detailContainerId = detailFragmentContainer.id
        when (screen) {
            is AppScreen.Chats -> {
                selectChatHint.visibility = View.VISIBLE
                detailFragmentContainer.visibility = View.GONE
                clearDetailFragment(detailContainerId)
            }
            is AppScreen.Messages -> {
                selectChatHint.visibility = View.GONE
                detailFragmentContainer.visibility = View.VISIBLE
                replaceIfNeeded(detailContainerId, messagesTag(screen.channel)) {
                    MessagesFragment.newInstance(screen.channel)
                }
            }
            is AppScreen.Image -> {
                selectChatHint.visibility = View.GONE
                detailFragmentContainer.visibility = View.VISIBLE
                replaceIfNeeded(detailContainerId, imageTag(screen.link)) {
                    ImageFragment.newInstance(screen.channel, screen.link)
                }
            }
            is AppScreen.Login -> Unit
        }
    }

    private fun replaceIfNeeded(containerId: Int, tag: String, factory: () -> Fragment) {
        val current = supportFragmentManager.findFragmentById(containerId)
        if (current != null && current.tag == tag) {
            return
        }
        supportFragmentManager.commit {
            setReorderingAllowed(true)
            replace(containerId, factory(), tag)
        }
    }

    private fun messagesTag(channel: String): String = "${MessagesFragment.TAG}:$channel"

    private fun imageTag(link: String): String = "${ImageFragment.TAG}:$link"

    private fun clearDetailFragment(detailContainerId: Int) {
        val current = supportFragmentManager.findFragmentById(detailContainerId) ?: return
        supportFragmentManager.commit {
            setReorderingAllowed(true)
            remove(current)
        }
    }

    private fun setupBackNavigation() {
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    when (val screen = mainViewModel.uiState.value.screen) {
                        is AppScreen.Image -> mainViewModel.closeImage()
                        is AppScreen.Messages -> {
                            if (isTwoPane) {
                                mainViewModel.closeChannel()
                            } else {
                                mainViewModel.goToChats()
                            }
                        }
                        is AppScreen.Chats -> finish()
                        is AppScreen.Login -> finish()
                    }
                }
            },
        )
    }
}
