package com.monokle.tyr.ui.chooser.adapter;

import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.monokle.tyr.R;
import com.monokle.tyr.ui.chooser.ProcessModel;

import java.util.List;
public class ProcessListAdapter extends RecyclerView.Adapter<ProcessListAdapter.AppViewHolder> {

    public interface OnAppSelectedListener {
        void onAppSelected(ProcessModel processInfo);
    }

    private final List<ProcessModel> process;
    private final PackageManager pm; // Added PackageManager
    private final OnAppSelectedListener listener;

    // Updated constructor to accept PackageManager
    public ProcessListAdapter(List<ProcessModel> process, PackageManager pm, OnAppSelectedListener listener) {
        this.process = process;
        this.pm = pm;
        this.listener = listener;
    }

    @NonNull
    @Override
    public AppViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_app, parent, false);
        return new AppViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AppViewHolder holder, int position) {
        ProcessModel processInfo = process.get(position);

        // 1. Set the Name
        holder.appName.setText(processInfo.name);

        // 2. Load the Icon via PackageManager
        try {
            // We use the package name (processInfo.name) to get the app icon
            holder.appIcon.setImageDrawable(pm.getApplicationIcon(processInfo.name));
        } catch (PackageManager.NameNotFoundException e) {
            // If it's a system process with no icon, set a default
            holder.appIcon.setImageResource(android.R.drawable.sym_def_app_icon);
        }

        holder.itemView.setOnClickListener(v -> listener.onAppSelected(processInfo));
    }

    @Override
    public int getItemCount() {
        return process.size();
    }

    static class AppViewHolder extends RecyclerView.ViewHolder {
        ImageView appIcon;
        TextView appName;

        AppViewHolder(@NonNull View itemView) {
            super(itemView);
            appIcon = itemView.findViewById(R.id.appIcon);
            appName = itemView.findViewById(R.id.appName);
        }
    }
}