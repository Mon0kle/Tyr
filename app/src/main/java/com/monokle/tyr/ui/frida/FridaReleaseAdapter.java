package com.monokle.tyr.ui.frida;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.monokle.tyr.R;

import java.io.File;
import java.util.List;
public class FridaReleaseAdapter extends RecyclerView.Adapter<FridaReleaseAdapter.VersionViewHolder> {

    private final List<FridaReleaseModel> releaseList;
    private final OnVersionClickListener listener;

    public interface OnVersionClickListener {
        void onVersionClick(FridaReleaseModel release);
    }

    public FridaReleaseAdapter(List<FridaReleaseModel> releaseList, OnVersionClickListener listener) {
        this.releaseList = releaseList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public VersionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_version, parent, false);
        return new VersionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VersionViewHolder holder, int position) {
        FridaReleaseModel release = releaseList.get(position);
        holder.versionText.setText(release.tag);

        // Logic to check if this specific file exists
        File internalDir = holder.itemView.getContext().getFilesDir();
        // We use the filename stored in the model (e.g., frida-server-16.x-android-arm)
        // but without the .xz extension as it is extracted
        String extractedName = release.fileName.replace(".xz", "");
        File file = new File(internalDir, extractedName);

        if (file.exists()) {
            holder.statusText.setText("Downloaded");
            holder.statusText.setTextColor(Color.parseColor("#4CAF50")); // Green
            holder.versionText.setAlpha(1.0f);
        } else {
            holder.statusText.setText("Not Downloaded");
            holder.statusText.setTextColor(Color.GRAY);
            holder.versionText.setAlpha(0.6f); // Dim the text slightly if not present
        }

        holder.itemView.setOnClickListener(v -> listener.onVersionClick(release));
    }

    @Override
    public int getItemCount() {
        return releaseList.size();
    }

    static class VersionViewHolder extends RecyclerView.ViewHolder {
        TextView versionText;
        TextView statusText; // The new TextView

        public VersionViewHolder(@NonNull View itemView) {
            super(itemView);
            versionText = itemView.findViewById(R.id.versionText);
            statusText = itemView.findViewById(R.id.statusText);
        }
    }
}