package com.monokle.tyr.ui.accessibility.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.monokle.tyr.R;

import org.json.JSONException;
import org.json.JSONObject;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class LogIDAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int VIEW_TYPE_HEADER = 0;
    private static final int VIEW_TYPE_LOG = 1;

    private List<String> logLines = new ArrayList<>();

    public void setLogLines(List<String> lines) {
        Collections.reverse(lines);
        this.logLines = lines;
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        return position == 0 ? VIEW_TYPE_HEADER : VIEW_TYPE_LOG;
    }

    @Override
    public int getItemCount() {
        return logLines.size() + 1;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == VIEW_TYPE_HEADER) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_logid_header, parent, false);
            return new HeaderViewHolder(view);
        } else {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_logid, parent, false);
            return new LogViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (holder.getItemViewType() == VIEW_TYPE_LOG) {
            String raw = logLines.get(position - 1);
            try {
                JSONObject json_data = new JSONObject(raw);
                LogViewHolder vh = (LogViewHolder) holder;
                vh.textTimestamp.setText(formatTimestamp(json_data.getString("timestamp")));
                vh.textAccessibility_id.setText(json_data.getString("view_id"));
            } catch (JSONException e) {
                throw new RuntimeException(e);
            }
        }
    }



    private String formatTimestamp(String millisStr) {
        try {
            long millis = Long.parseLong(millisStr);
            DateFormat df = new SimpleDateFormat("MM/dd/yy HH:mm", Locale.getDefault());
            return df.format(new Date(millis));
        } catch (Exception e) {
            return millisStr;
        }
    }

    static class HeaderViewHolder extends RecyclerView.ViewHolder {
        public HeaderViewHolder(@NonNull View itemView) {
            super(itemView);
        }
    }

    static class LogViewHolder extends RecyclerView.ViewHolder {
        TextView textTimestamp, textAccessibility_id;

        public LogViewHolder(@NonNull View itemView) {
            super(itemView);
            textTimestamp = itemView.findViewById(R.id.textTimestamp);
            textAccessibility_id = itemView.findViewById(R.id.accessibility_id);
        }
    }
}
