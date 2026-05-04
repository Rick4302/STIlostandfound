package com.example.stilostandfound;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

public class ToastHelper {

    public static void show(Context context, String message) {
        show(context, message, Toast.LENGTH_SHORT);
    }

    public static void showLong(Context context, String message) {
        show(context, message, Toast.LENGTH_LONG);
    }

    // TO THIS
public static void show(Context context, String message, int duration) {        View layout = LayoutInflater.from(context)
                .inflate(R.layout.toast_custom, null);
        TextView tvMessage = layout.findViewById(R.id.tvToastMessage);
        tvMessage.setText(message);

        Toast toast = new Toast(context);
        toast.setDuration(duration);
        toast.setView(layout);
        toast.show();
    }
}