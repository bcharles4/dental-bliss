package com.bliss.dental;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bliss.dental.R;

import java.util.List;

public class TimeSlotAdapter extends RecyclerView.Adapter<TimeSlotAdapter.TimeSlotViewHolder> {

    private List<String> timeSlots;
    private OnTimeSlotClickListener listener;
    private int selectedPosition = -1;

    public interface OnTimeSlotClickListener {
        void onTimeSlotClick(String timeSlot);
    }

    public TimeSlotAdapter(List<String> timeSlots, OnTimeSlotClickListener listener) {
        this.timeSlots = timeSlots;
        this.listener = listener;
    }

    @NonNull
    @Override
    public TimeSlotViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_time_slot, parent, false);
        return new TimeSlotViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TimeSlotViewHolder holder, int position) {
        String timeSlot = timeSlots.get(position);
        holder.bind(timeSlot, position == selectedPosition);
    }

    @Override
    public int getItemCount() {
        return timeSlots.size();
    }

    public void setSelectedPosition(int position) {
        int previousPosition = selectedPosition;
        selectedPosition = position;
        if (previousPosition != -1) notifyItemChanged(previousPosition);
        if (position != -1) notifyItemChanged(position);
    }

    class TimeSlotViewHolder extends RecyclerView.ViewHolder {
        private TextView tvTimeSlot;

        TimeSlotViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTimeSlot = itemView.findViewById(R.id.tvTimeSlot);
        }

        void bind(String timeSlot, boolean isSelected) {
            tvTimeSlot.setText(timeSlot);

            if (isSelected) {
                tvTimeSlot.setBackgroundResource(R.drawable.time_slot_selected);
                tvTimeSlot.setTextColor(Color.WHITE);
            } else {
                tvTimeSlot.setBackgroundResource(R.drawable.time_slot_background);
                tvTimeSlot.setTextColor(Color.BLACK);
            }

            itemView.setOnClickListener(v -> {
                setSelectedPosition(getAdapterPosition());
                listener.onTimeSlotClick(timeSlot);
            });
        }
    }
}