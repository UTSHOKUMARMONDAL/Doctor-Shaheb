package com.micronimbus.doctorshaheb;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class MyOrdersActivity extends AppCompatActivity {

    RecyclerView recyclerView;
    MyOrderAdapter adapter;
    ArrayList<OrderModel> orderList;

    FirebaseUser currentUser;
    DatabaseReference myOrdersRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_orders);

        ImageButton backBtn = findViewById(R.id.back);
        backBtn.setOnClickListener(v -> {
            startActivity(new Intent(this, BuyMedicineActivity.class));
            finish();
        });

        recyclerView = findViewById(R.id.myOrdersRecycler);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        orderList = new ArrayList<>();
        adapter = new MyOrderAdapter(orderList);
        recyclerView.setAdapter(adapter);

        currentUser = FirebaseAuth.getInstance().getCurrentUser();

        if (currentUser == null) {
            Toast.makeText(this, "Please log in to view your orders", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // IMPORTANT: only this user's node — never Order/ at the root
        myOrdersRef = FirebaseDatabase.getInstance()
                .getReference("Order")
                .child(currentUser.getUid());

        fetchMyOrders();
    }

    private void fetchMyOrders() {
        myOrdersRef.addValueEventListener(new ValueEventListener() {
            @Override

            public void onDataChange(@NonNull DataSnapshot snapshot) {

                orderList.clear();

                for (DataSnapshot orderSnap : snapshot.getChildren()) {

                    String orderId = orderSnap.getKey();
                    String userId = orderSnap.child("userId").getValue(String.class);
                    String userName = orderSnap.child("userName").getValue(String.class);
                    String address = orderSnap.child("address").getValue(String.class);
                    String orderTime = orderSnap.child("orderTime").getValue(String.class);
                    Integer totalPrice = orderSnap.child("totalPrice").getValue(Integer.class);
                    String status = orderSnap.child("status").getValue(String.class);

                    // Don't show cancelled orders on the user's side
                    if ("Cancelled".equals(status)) {
                        continue;
                    }

                    OrderModel order = new OrderModel(
                            orderId,
                            userId,
                            userName,
                            address,
                            orderTime,
                            totalPrice != null ? totalPrice : 0,
                            status != null ? status : "Active"
                    );

                    order.items = new ArrayList<>();
                    DataSnapshot itemsSnap = orderSnap.child("items");
                    if (itemsSnap.exists()) {
                        for (DataSnapshot itemNode : itemsSnap.getChildren()) {
                            Map<String, Object> itemMap = new HashMap<>();
                            for (DataSnapshot field : itemNode.getChildren()) {
                                itemMap.put(field.getKey(), field.getValue());
                            }
                            order.items.add(itemMap);
                        }
                    }

                    orderList.add(order);
                }

                // Show most recent order first
                java.util.Collections.reverse(orderList);
                adapter.notifyDataSetChanged();

                if (orderList.isEmpty()) {
                    Toast.makeText(MyOrdersActivity.this, "You have no orders yet", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(MyOrdersActivity.this,
                        "Failed to load your orders", Toast.LENGTH_SHORT).show();
            }
        });
    }
}