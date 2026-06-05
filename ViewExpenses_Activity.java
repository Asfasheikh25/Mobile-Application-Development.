package com.example.myapplicationexpensetracker;

import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;

public class ViewExpenses_Activity extends AppCompatActivity {

    private ListView listView;
    private ArrayList<Expense> expenseList;
    private ArrayAdapter<String> adapter;
    private ArrayList<String> displayList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_view_expenses2);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        listView = findViewById(R.id.listView);
        loadExpenses();

        listView.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                new AlertDialog.Builder(ViewExpenses_Activity.this)
                        .setTitle("Delete Expense")
                        .setMessage("Are you sure you want to delete this expense?")
                        .setPositiveButton("Yes", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                deleteExpense(position);
                            }
                        })
                        .setNegativeButton("No", null)
                        .show();
                return true;
            }
        });
    }

    private void loadExpenses() {
        SharedPreferences sp = getSharedPreferences("ExpenseApp", MODE_PRIVATE);
        String json = sp.getString("data", null);
        Type type = new TypeToken<ArrayList<Expense>>() {}.getType();
        expenseList = new Gson().fromJson(json, type);
        if (expenseList == null) {
            expenseList = new ArrayList<>();
        }

        displayList = new ArrayList<>();
        for (Expense e : expenseList) {
            displayList.add(e.getCategory() + ": $" + e.getAmount() + "\n" + e.getDate() + " - " + e.getNote());
        }

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, displayList);
        listView.setAdapter(adapter);
    }

    private void deleteExpense(int position) {
        expenseList.remove(position);
        displayList.remove(position);
        adapter.notifyDataSetChanged();

        SharedPreferences sp = getSharedPreferences("ExpenseApp", MODE_PRIVATE);
        SharedPreferences.Editor editor = sp.edit();
        String json = new Gson().toJson(expenseList);
        editor.putString("data", json);
        editor.apply();

        Toast.makeText(this, "Expense deleted", Toast.LENGTH_SHORT).show();
    }
}
