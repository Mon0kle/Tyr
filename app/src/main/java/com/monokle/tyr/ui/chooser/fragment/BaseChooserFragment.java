package com.monokle.tyr.ui.chooser.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.monokle.tyr.R;
import com.monokle.tyr.databinding.FragmentAppchooserBinding;
import com.monokle.tyr.ui.DropdownController;

import java.util.List;

public abstract class BaseChooserFragment<T> extends Fragment {

    protected FragmentAppchooserBinding binding;
    private DropdownController dropdownController;
    protected List<T> dataList;

    protected String selectedId = null;
    protected String selectedName = null;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentAppchooserBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding.activityTitle.setText(String.format("Choose %s", getTargetTypeLabel()));
        dropdownController = new DropdownController(
                binding.buttonChooseApp,
                binding.dropdownRecyclerView,
                binding.chevronIcon,
                requireActivity().getWindow());
        setupClickListeners();
        loadDataAsync();
    }

    private void setupClickListeners() {
        binding.buttonChooseApp.setOnClickListener(v -> {
            if (dataList != null && !dataList.isEmpty()) {
                dropdownController.toggle(() -> {
                    binding.dropdownRecyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
                    binding.dropdownRecyclerView.setAdapter(onCreateAdapter(dataList));
                });
            } else {
                Toast.makeText(requireContext(), getString(R.string.chooser_still_loading_toast), Toast.LENGTH_SHORT).show();
            }
        });
    }

    protected void onItemSelected(String id, String name) {
        this.selectedId = id;
        this.selectedName = name;
        if (binding != null) binding.textSelectedApp.setText(name);
        dropdownController.close();

        Bundle result = new Bundle();
        result.putString("selected_id", id);
        result.putString("selected_name", name);
        getParentFragmentManager().setFragmentResult("chooser_result", result);
    }

    /** Locks/unlocks the selector once a choice has been made (keeps it visible but non-interactive). */
    public void setSelectorEnabled(boolean enabled) {
        if (binding == null) return;
        binding.buttonChooseApp.setEnabled(enabled);
        binding.buttonChooseApp.setAlpha(enabled ? 1f : 0.5f);
        if (!enabled && dropdownController != null) {
            dropdownController.close();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        dropdownController.cleanup();
        binding = null;
    }

    protected abstract String getTargetTypeLabel();
    protected abstract void loadDataAsync();
    protected abstract RecyclerView.Adapter onCreateAdapter(List<T> data);
}
