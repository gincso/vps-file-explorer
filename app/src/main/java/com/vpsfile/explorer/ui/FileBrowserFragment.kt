package com.vpsfile.explorer.ui

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.snackbar.Snackbar
import com.vpsfile.explorer.FileListAdapter
import com.vpsfile.explorer.MainActivity
import com.vpsfile.explorer.R
import com.vpsfile.explorer.databinding.FragmentFileBrowserBinding
import com.vpsfile.explorer.model.RemoteFile
import kotlinx.coroutines.launch

class FileBrowserFragment : Fragment() {

    private var _binding: FragmentFileBrowserBinding? = null
    private val binding get() = _binding!!
    private val viewModel: FileBrowserViewModel by lazy {
        (requireActivity() as MainActivity).let {
            androidx.lifecycle.ViewModelProvider(it)[FileBrowserViewModel::class.java]
        }
    }
    private lateinit var adapter: FileListAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFileBrowserBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupToolbar()
        setupBottomBar()

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    renderState(state)
                }
            }
        }

        viewModel.loadDirectory("/root")
    }

    private fun setupRecyclerView() {
        adapter = FileListAdapter(
            onClick = { file ->
                if (file.isDirectory) {
                    viewModel.loadDirectory(file.path)
                } else {
                    showFileOptionsDialog(file)
                }
            },
            onLongClick = { file ->
                showFileOptionsDialog(file)
            }
        )
        binding.fileList.layoutManager = LinearLayoutManager(requireContext())
        binding.fileList.adapter = adapter
    }

    private fun setupToolbar() {
        binding.toolbar.setNavigationOnClickListener {
            viewModel.goBack()
        }
        binding.toolbar.setNavigationIcon(R.drawable.ic_back)
    }

    private fun setupBottomBar() {
        binding.btnRefresh.setOnClickListener {
            viewModel.refresh()
        }
        binding.btnNewFolder.setOnClickListener {
            showNewFolderDialog()
        }
        binding.btnUpload.setOnClickListener {
            Toast.makeText(requireContext(), "Select a file to upload", Toast.LENGTH_SHORT).show()
        }
        binding.btnDisconnect.setOnClickListener {
            viewModel.disconnect()
            parentFragmentManager.popBackStack()
        }
    }

    private fun renderState(state: FileBrowserUiState) {
        binding.currentPath.text = "  ${state.currentPath}"

        when {
            state.isLoading -> {
                binding.loadingBar.visibility = View.VISIBLE
                binding.fileList.visibility = View.GONE
                binding.emptyView.visibility = View.GONE
            }
            state.error != null -> {
                binding.loadingBar.visibility = View.GONE
                binding.fileList.visibility = View.GONE
                binding.emptyView.visibility = View.VISIBLE
                binding.emptyView.text = "Error: ${state.error}"
            }
            state.files.isEmpty() -> {
                binding.loadingBar.visibility = View.GONE
                binding.fileList.visibility = View.GONE
                binding.emptyView.visibility = View.VISIBLE
                binding.emptyView.text = getString(R.string.empty_dir)
            }
            else -> {
                binding.loadingBar.visibility = View.GONE
                binding.fileList.visibility = View.VISIBLE
                binding.emptyView.visibility = View.GONE
                adapter.submitList(state.files)
            }
        }
    }

    private fun showFileOptionsDialog(file: RemoteFile) {
        val options = mutableListOf<String>().apply {
            if (!file.isDirectory) add(getString(R.string.download))
            add(getString(R.string.rename))
            add(getString(R.string.delete))
        }

        AlertDialog.Builder(requireContext())
            .setTitle(file.name)
            .setItems(options.toTypedArray()) { _, which ->
                when (options[which]) {
                    getString(R.string.download) -> downloadFile(file)
                    getString(R.string.rename) -> showRenameDialog(file)
                    getString(R.string.delete) -> confirmDelete(file)
                }
            }
            .show()
    }

    private fun downloadFile(file: RemoteFile) {
        viewModel.downloadFile(file) { success ->
            val msg = if (success) "Downloaded: ${file.name}" else "Download failed"
            Snackbar.make(binding.root, msg, Snackbar.LENGTH_SHORT).show()
        }
    }

    private fun showRenameDialog(file: RemoteFile) {
        val input = EditText(requireContext())
        input.setText(file.name)
        input.setSelection(file.name.length)

        AlertDialog.Builder(requireContext())
            .setTitle(getString(R.string.rename))
            .setView(input)
            .setPositiveButton("OK") { _, _ ->
                val newName = input.text.toString().trim()
                if (newName.isNotEmpty()) {
                    viewModel.renameFile(file, newName)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun confirmDelete(file: RemoteFile) {
        AlertDialog.Builder(requireContext())
            .setTitle("Delete ${file.name}?")
            .setMessage("This action cannot be undone.")
            .setPositiveButton("Delete") { _, _ -> viewModel.deleteFile(file) }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showNewFolderDialog() {
        val input = EditText(requireContext())

        AlertDialog.Builder(requireContext())
            .setTitle(getString(R.string.new_folder))
            .setView(input)
            .setPositiveButton("Create") { _, _ ->
                val name = input.text.toString().trim()
                if (name.isNotEmpty()) {
                    viewModel.createDirectory(name)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
