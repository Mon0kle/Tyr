package com.monokle.tyr.ui.home;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.monokle.tyr.R;
import com.monokle.tyr.Utils;
import com.monokle.tyr.databinding.FragmentHomeBinding;
import com.monokle.tyr.ui.accessibility.AccessibilityActivity;
import com.monokle.tyr.ui.frida.FridaActivity;
import com.monokle.tyr.ui.memorydump.MemoryDumpActivity;
import com.monokle.tyr.ui.overlay.OverlayActivity;
import com.monokle.tyr.ui.screenshot.ScreenshotActivity;

import java.util.Arrays;
import java.util.List;

public class HomeFragment extends Fragment {

    private FragmentHomeBinding binding;
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        boolean isRooted = Utils.getBool(requireContext(), "isrooted", false);

        List<TestItem> tests = Arrays.asList(
                new TestItem("Accessibility", "Service-based screen reading", R.drawable.ic_test_accessibility, true),
                new TestItem("Overlay", "Simulates credential theft", R.drawable.ic_test_overlay, true),
                new TestItem("Screenshot", "Captures screen content", R.drawable.ic_test_screenshot, true),
                new TestItem("Frida", "Dynamic instrumentation toolkit", R.drawable.ic_test_frida, isRooted),
                new TestItem("Memory dump", "Extracts process memory", R.drawable.ic_test_memory, isRooted)
        );

        binding.rvTests.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvTests.setAdapter(new TestAdapter(tests, (item, position) -> {
            switch (item.getName()) {
                case "Accessibility":
                    startActivity(new Intent(requireActivity(), AccessibilityActivity.class)); break;
                case "Overlay":
                    startActivity(new Intent(requireActivity(), OverlayActivity.class)); break;
                case "Frida":
                    startActivity(new Intent(requireActivity(), FridaActivity.class)); break;
                case "Memory dump":
                    startActivity(new Intent(requireActivity(), MemoryDumpActivity.class)); break;
                case "Screenshot":
                    startActivity(new Intent(requireActivity(), ScreenshotActivity.class)); break;
            }
        }));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
