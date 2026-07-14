package com.vpsfile.explorer

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import com.vpsfile.explorer.databinding.ActivityMainBinding
import com.vpsfile.explorer.ui.FileBrowserFragment
import com.vpsfile.explorer.ui.FileBrowserViewModel
import com.vpsfile.explorer.ui.LoginFragment
import com.vpsfile.explorer.ui.LoginViewModel

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val loginViewModel: LoginViewModel by lazy {
        androidx.lifecycle.ViewModelProvider(this)[LoginViewModel::class.java]
    }
    private val fileBrowserViewModel: FileBrowserViewModel by lazy {
        androidx.lifecycle.ViewModelProvider(this)[FileBrowserViewModel::class.java]
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, LoginFragment())
                .commit()
        }

        supportFragmentManager.addOnBackStackChangedListener {
            val current = supportFragmentManager.findFragmentById(R.id.fragment_container)
            if (current is FileBrowserFragment) {
                fileBrowserViewModel.setSshClient(loginViewModel.sshClient)
            }
        }
    }

    fun navigateToBrowser() {
        fileBrowserViewModel.setSshClient(loginViewModel.sshClient)
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, FileBrowserFragment())
            .addToBackStack(null)
            .commit()
    }
}
