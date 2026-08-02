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

public class MyOrderAdapter extends RecyclerView.Adapter<MyOrderAdapter.ViewHolder> {

    ArrayList<OrderModel> orderList;

    public MyOrderAdapter(ArrayList<OrderModel> orderList) {
        this.orderList = orderList;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_my_order, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {

        OrderModel order = orderList.get(position);

        holder.address.setText("Delivery Address: " + order.address);
        holder.orderTime.setText("Ordered: " + order.orderTime);
        holder.totalPrice.setText("Total: ৳ " + order.totalPrice);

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

        holder.btnCancel.setOnClickListener(v -> {
            new AlertDialog.Builder(v.getContext())
                    .setTitle("Cancel Order")
                    .setMessage("Are you sure you want to cancel this order?")
                    .setPositiveButton("Yes, Cancel", (dialog, which) -> {
                        FirebaseDatabase.getInstance()
                                .getReference("Order")
                                .child(order.userId)
                                .child(order.orderId)
                                .child("status")
                                .setValue("Cancelled")
                                .addOnSuccessListener(unused ->
                                        Toast.makeText(v.getContext(), "Order cancelled", Toast.LENGTH_SHORT).show())
                                .addOnFailureListener(e ->
                                        Toast.makeText(v.getContext(), "Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                        // The ValueEventListener in MyOrdersActivity will auto-refresh
                        // and this order will disappear since status == "Cancelled"
                    })
                    .setNegativeButton("No", null)
                    .show();
        });
    }

    @Override
    public int getItemCount() {
        return orderList.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {

        TextView address, orderTime, totalPrice;
        LinearLayout itemsContainer;
        Button btnCancel;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            address = itemView.findViewById(R.id.tvAddress);
            orderTime = itemView.findViewById(R.id.tvOrderTime);
            totalPrice = itemView.findViewById(R.id.tvTotalPrice);
            itemsContainer = itemView.findViewById(R.id.itemsContainer);
            btnCancel = itemView.findViewById(R.id.btnCancelOrder);
        }
    }
}