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

import java.util.List;

public class AppListAdapter extends RecyclerView.Adapter<AppListAdapter.AppViewHolder> {

    public interface OnAppSelectedListener {
        void onAppSelected(ResolveInfo appInfo);
    }

    private final List<ResolveInfo> apps;
    private final PackageManager pm;
    private final OnAppSelectedListener listener;

    public AppListAdapter(List<ResolveInfo> apps, PackageManager pm, OnAppSelectedListener listener) {
        this.apps = apps;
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
        ResolveInfo appInfo = apps.get(position);
        holder.appName.setText(appInfo.loadLabel(pm));
        holder.appIcon.setImageDrawable(appInfo.loadIcon(pm));
        holder.itemView.setOnClickListener(v -> listener.onAppSelected(appInfo));
    }

    @Override
    public int getItemCount() {
        return apps.size();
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
