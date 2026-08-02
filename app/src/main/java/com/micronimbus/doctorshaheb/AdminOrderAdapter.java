package com.micronimbus.doctorshaheb;

import android.app.AlertDialog;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.FirebaseDatabase;

import java.util.ArrayList;
import java.util.Map;

public class AdminOrderAdapter extends RecyclerView.Adapter<AdminOrderAdapter.ViewHolder> {

    ArrayList<OrderModel> orderList;

    public AdminOrderAdapter(ArrayList<OrderModel> orderList) {
        this.orderList = orderList;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_admin_order, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {

        OrderModel order = orderList.get(position);

        holder.userName.setText("User: " + order.userName);
        holder.address.setText("Address: " + order.address);
        holder.orderTime.setText("Time: " + order.orderTime);
        holder.totalPrice.setText("Total: ৳ " + order.totalPrice);

        // Status text
        if ("Cancelled".equals(order.status)) {
            holder.status.setText("Status: Cancelled");
            holder.status.setTextColor(0xFFD32F2F); // red
        } else {
            holder.status.setText("Status: Active");
            holder.status.setTextColor(0xFF2E7D32); // green
        }

        holder.itemsContainer.removeAllViews();

        if (order.items != null) {
            for (Map<String, Object> item : order.items) {
                String name = item.get("name") != null ? item.get("name").toString() : "";
                String price = item.get("price") != null ? item.get("price").toString() : "0";
                String qty = item.get("quantity") != null ? item.get("quantity").toString() : "0";

                TextView tv = new TextView(holder.itemView.getContext());
                tv.setText(name + " - ৳" + price + " x " + qty);
                holder.itemsContainer.addView(tv);
            }
        }

        // Delete button click
        holder.btnDelete.setOnClickListener(v -> {
            new AlertDialog.Builder(v.getContext())
                    .setTitle("Delete Order")
                    .setMessage("Are you sure you want to delete this order?")
                    .setPositiveButton("Delete", (dialog, which) -> {
                        FirebaseDatabase.getInstance()
                                .getReference("Order")
                                .child(order.userId)
                                .child(order.orderId)
                                .removeValue()
                                .addOnSuccessListener(unused ->
                                        Toast.makeText(v.getContext(), "Order deleted", Toast.LENGTH_SHORT).show())
                                .addOnFailureListener(e ->
                                        Toast.makeText(v.getContext(), "Failed to delete: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                        // No need to manually remove from orderList — the ValueEventListener
                        // in AdminOrderActivity will auto-refresh the list.
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });
    }

    @Override
    public int getItemCount() {
        return orderList.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {

        TextView userName, address, orderTime, totalPrice, status;
        LinearLayout itemsContainer;
        Button btnDelete;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);

            userName = itemView.findViewById(R.id.tvUserName);
            address = itemView.findViewById(R.id.tvAddress);
            orderTime = itemView.findViewById(R.id.tvOrderTime);
            totalPrice = itemView.findViewById(R.id.tvTotalPrice);
            status = itemView.findViewById(R.id.tvStatus);
            itemsContainer = itemView.findViewById(R.id.itemsContainer);
            btnDelete = itemView.findViewById(R.id.btnDeleteOrder);
        }
    }
}