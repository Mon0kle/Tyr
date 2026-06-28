package com.monokle.tyr.ui.accessibility.adapter;

import android.util.Log;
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

public class LogAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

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
                    .inflate(R.layout.item_log_header, parent, false);
            return new HeaderViewHolder(view);
        } else {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_log, parent, false);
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
                Log.e("json",json_data.toString());
                vh.textTimestamp.setText(formatTimestamp(json_data.getString("timestamp")));
                vh.textEventType.setText(json_data.getString("Event_type"));
                if (json_data.has("data")) {
                    vh.textMessage.setText(json_data.getString("data"));
                } else {
                    vh.textMessage.setText("");
                }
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
        TextView textTimestamp, textEventType, textMessage;

        public LogViewHolder(@NonNull View itemView) {
            super(itemView);
            textTimestamp = itemView.findViewById(R.id.textTimestamp);
            textEventType = itemView.findViewById(R.id.textEventType);
            textMessage = itemView.findViewById(R.id.textMessage);
        }
    }
}
