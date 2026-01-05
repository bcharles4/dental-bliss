package com.bliss.dental;
import android.graphics.Color;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bliss.dental.R;

import java.util.List;
import java.util.Map;

public class CalendarDayAdapter extends RecyclerView.Adapter<CalendarDayAdapter.DayViewHolder> {

    private static final String TAG = "CalendarDayAdapter";
    private List<CalendarDay> days;
    private OnDayClickListener listener;
    private int selectedPosition = -1;
    private Map<String, Integer> appointmentCounts;
    private Map<String, List<String>> availableSlots;

    public interface OnDayClickListener {
        void onDayClick(CalendarDay day);
    }

    public CalendarDayAdapter(List<CalendarDay> days, OnDayClickListener listener) {
        this.days = days;
        this.listener = listener;
        Log.d(TAG, "Adapter created with " + days.size() + " days");
    }

    public void updateAppointmentData(Map<String, Integer> appointmentCounts, Map<String, List<String>> availableSlots) {
        this.appointmentCounts = appointmentCounts;
        this.availableSlots = availableSlots;
        notifyDataSetChanged();
        Log.d(TAG, "Appointment data updated");
    }

    public void updateDays(List<CalendarDay> newDays) {
        this.days = newDays;
        this.selectedPosition = -1;
        notifyDataSetChanged();
        Log.d(TAG, "Days updated: " + newDays.size());
    }

    @NonNull
    @Override
    public DayViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_calendar_day, parent, false);
        return new DayViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DayViewHolder holder, int position) {
        CalendarDay day = days.get(position);

        // Get appointment count and availability for this day
        int appointmentCount = 0;
        boolean hasAvailableSlots = false;

        if (!day.isEmpty() && appointmentCounts != null) {
            String dateKey = day.getFormattedDate();
            appointmentCount = appointmentCounts.getOrDefault(dateKey, 0);

            if (availableSlots != null && availableSlots.containsKey(dateKey)) {
                List<String> slots = availableSlots.get(dateKey);
                hasAvailableSlots = slots != null && !slots.isEmpty();
            }
        }

        holder.bind(day, position == selectedPosition, appointmentCount, hasAvailableSlots);
    }

    @Override
    public int getItemCount() {
        return days.size();
    }

    public void setSelectedPosition(int position) {
        int previousPosition = selectedPosition;
        selectedPosition = position;
        if (previousPosition != -1) notifyItemChanged(previousPosition);
        if (position != -1) notifyItemChanged(position);
    }

    class DayViewHolder extends RecyclerView.ViewHolder {
        private TextView tvDay;
        private TextView tvAppointmentCount;
        private View availabilityIndicator;

        DayViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDay = itemView.findViewById(R.id.tvDay);
            tvAppointmentCount = itemView.findViewById(R.id.tvAppointmentCount);
            availabilityIndicator = itemView.findViewById(R.id.availabilityIndicator);
        }

        void bind(CalendarDay day, boolean isSelected, int appointmentCount, boolean hasAvailableSlots) {
            if (day.isEmpty()) {
                tvDay.setText("");
                tvDay.setBackgroundResource(android.R.color.transparent);
                tvDay.setTextColor(Color.TRANSPARENT);

                if (tvAppointmentCount != null) tvAppointmentCount.setVisibility(View.GONE);
                if (availabilityIndicator != null) availabilityIndicator.setVisibility(View.GONE);

                itemView.setEnabled(false);
                itemView.setOnClickListener(null);
            } else {
                tvDay.setText(String.valueOf(day.getDay()));
                itemView.setEnabled(true);

                // Appointment count indicator
                if (tvAppointmentCount != null) {
                    if (appointmentCount > 0) {
                        tvAppointmentCount.setVisibility(View.VISIBLE);
                        tvAppointmentCount.setText(String.valueOf(appointmentCount));
                    } else {
                        tvAppointmentCount.setVisibility(View.GONE);
                    }
                }

                // Availability indicator
                if (availabilityIndicator != null) {
                    if (hasAvailableSlots && !day.isPast()) {
                        availabilityIndicator.setVisibility(View.VISIBLE);
                    } else {
                        availabilityIndicator.setVisibility(View.GONE);
                    }
                }

                // Selection and styling
                if (isSelected) {
                    tvDay.setBackgroundResource(R.drawable.calendar_day_selected);
                    tvDay.setTextColor(Color.WHITE);
                } else {
                    tvDay.setBackgroundResource(R.drawable.calendar_day_background);

                    if (day.isToday()) {
                        tvDay.setTextColor(Color.RED);
                    } else if (day.isPast()) {
                        tvDay.setTextColor(Color.LTGRAY);
                    } else {
                        tvDay.setTextColor(hasAvailableSlots ? Color.parseColor("#2E7D32") : Color.parseColor("#757575"));
                    }
                }

                // Click listener
                boolean isClickable = !day.isPast() && !day.isEmpty() && hasAvailableSlots;
                if (isClickable) {
                    itemView.setAlpha(1.0f);
                    itemView.setOnClickListener(v -> {
                        setSelectedPosition(getAdapterPosition());
                        listener.onDayClick(day);
                    });
                } else {
                    itemView.setAlpha(0.6f);
                    itemView.setOnClickListener(null);
                }
            }
        }
    }
}