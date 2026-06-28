package com.monokle.tyr.ui.log;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.monokle.tyr.databinding.FragmentLogBinding;
import java.util.ArrayList;
import java.util.List;

public class LogFragment extends Fragment {

    private FragmentLogBinding binding;
    private LogViewModel viewModel; // The new data source

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentLogBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Scope to parent fragment if available, otherwise fall back to the host Activity.
        if (getParentFragment() != null) {
            viewModel = new ViewModelProvider(requireParentFragment()).get(LogViewModel.class);
        } else {
            viewModel = new ViewModelProvider(requireActivity()).get(LogViewModel.class);
        }
        viewModel.getLogs().observe(getViewLifecycleOwner(), this::renderLogs);
    }

    // These methods now just pass the data to the ViewModel
    public void appendLog(String message) {
        if (viewModel != null) viewModel.appendLog(message);
    }

    public void replaceLastLog(String message) {
        if (viewModel != null) viewModel.replaceLastLog(message);
    }

    private void renderLogs(List<String> logs) {
        if (binding == null) return;

        StringBuilder sb = new StringBuilder();
        for (String line : logs) {
            sb.append(line).append("\n");
        }

        // FIX: Explicitly clear and invalidate to force a clean redraw
        binding.logTextView.setText("");
        binding.logTextView.setText(sb.toString());
        binding.logTextView.invalidate(); // Force the view to redraw its pixels

        binding.logScrollView.post(() -> {
            if (binding != null) {
                binding.logScrollView.fullScroll(View.FOCUS_DOWN);
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}