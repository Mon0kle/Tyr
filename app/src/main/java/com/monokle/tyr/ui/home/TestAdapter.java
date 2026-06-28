package com.monokle.tyr.ui.home;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.monokle.tyr.R;

import java.util.List;

public class TestAdapter extends RecyclerView.Adapter<TestAdapter.ViewHolder> {

    public interface OnTestClickListener {
        void onTestClick(TestItem item, int position);
    }

    private final List<TestItem> items;
    private final OnTestClickListener listener;

    public TestAdapter(List<TestItem> items, OnTestClickListener listener) {
        this.items = items;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_test, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        TestItem item = items.get(position);
        holder.tvTestName.setText(item.getName());
        holder.tvTestDescription.setText(item.getDescription());
        holder.imgTestIcon.setImageResource(item.getIconRes());

        holder.itemView.setAlpha(item.isEnabled() ? 1.0f : 0.4f);

        holder.itemView.setOnClickListener(v -> {
            if (item.isEnabled()) {
                if (listener != null) listener.onTestClick(item, position);
            } else {
                Toast.makeText(v.getContext(), v.getContext().getString(R.string.test_root_required_toast), Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView imgTestIcon;
        final TextView tvTestName;
        final TextView tvTestDescription;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            imgTestIcon = itemView.findViewById(R.id.imgTestIcon);
            tvTestName = itemView.findViewById(R.id.tvTestName);
            tvTestDescription = itemView.findViewById(R.id.tvTestDescription);
        }
    }
}
