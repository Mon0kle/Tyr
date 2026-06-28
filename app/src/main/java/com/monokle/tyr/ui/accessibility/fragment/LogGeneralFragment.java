package com.monokle.tyr.ui.accessibility.fragment;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.monokle.tyr.R;
import com.monokle.tyr.ui.accessibility.adapter.LogAdapter;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;


public class LogGeneralFragment extends Fragment {
    private LogAdapter logAdapter;
    private static final String FILE_NAME = "accessibility_log.txt";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_log_tab, container, false);
        RecyclerView recyclerView = view.findViewById(R.id.recycler);
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setHasFixedSize(true);
        logAdapter = new LogAdapter();
        recyclerView.setAdapter(logAdapter);
        return recyclerView;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadLog(); // ← reload when this tab becomes visible
    }

    private void loadLog() {

        File dir = new File(requireContext().getFilesDir(), "Accessibility");
        File file = new File(dir, FILE_NAME);

        List<String> lines = new ArrayList<>();

        if (!file.exists()) {
            // no file yet, maybe return an empty list or handle differently
            return;
        }

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                lines.add(line);
                Log.e("line",line);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        logAdapter.setLogLines(lines);

    }
}
