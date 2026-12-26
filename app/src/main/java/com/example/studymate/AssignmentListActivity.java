package com.example.studymate;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.studymate.adapters.AssignmentAdapter;
import com.example.studymate.database.DatabaseHelper;
import com.example.studymate.models.Assignment;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.Snackbar;
import java.util.ArrayList;
import java.util.List;

public class AssignmentListActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private AssignmentAdapter adapter;
    private DatabaseHelper dbHelper;
    private List<Assignment> allAssignments = new ArrayList<>();
    private List<Assignment> filteredAssignments = new ArrayList<>();
    private LinearLayout layoutEmptyState;
    private SearchView searchView;
    private String filterSubject;
    private String filterStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_assignment_list);

        dbHelper = new DatabaseHelper(this);
        recyclerView = findViewById(R.id.recyclerView);
        layoutEmptyState = findViewById(R.id.layoutEmptyState);
        searchView = findViewById(R.id.searchView);
        FloatingActionButton fabAdd = findViewById(R.id.fabAdd);

        filterSubject = getIntent().getStringExtra("FILTER_SUBJECT");
        filterStatus = getIntent().getStringExtra("FILTER_STATUS");

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new AssignmentAdapter(this, filteredAssignments);
        recyclerView.setAdapter(adapter);

        // Add button click
        fabAdd.setOnClickListener(v -> {
            startActivity(new Intent(AssignmentListActivity.this, AddAssignmentActivity.class));
        });

        // Search Bar listener
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                filterList(query);
                return false;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                filterList(newText);
                return true;
            }
        });

        // Swipe-to-Delete with Undo Snackbar
        ItemTouchHelper.SimpleCallback swipeCallback = new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT) {
            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, @NonNull RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getAdapterPosition();
                Assignment deletedItem = adapter.getItemAt(position);

                // Delete from DB and list
                dbHelper.deleteAssignment(deletedItem.getId());
                adapter.removeItem(position);
                allAssignments.remove(deletedItem);
                checkEmptyState();

                // Undo Snackbar
                Snackbar.make(recyclerView, "Deleted: " + deletedItem.getTitle(), Snackbar.LENGTH_LONG)
                        .setAction("UNDO", v -> {
                            dbHelper.insertAssignment(deletedItem);
                            loadAssignments();
                        }).show();
            }
        };
        new ItemTouchHelper(swipeCallback).attachToRecyclerView(recyclerView);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadAssignments();
    }

    private void loadAssignments() {
        allAssignments.clear();
        List<Assignment> dbList = dbHelper.getAllAssignments();

        for (Assignment a : dbList) {
            boolean matchesSubject = (filterSubject == null || filterSubject.isEmpty())
                    || a.getSubject().equalsIgnoreCase(filterSubject);

            boolean matchesStatus = true;
            if ("PENDING".equalsIgnoreCase(filterStatus)) {
                matchesStatus = (a.getIsCompleted() == 0);
            } else if ("COMPLETED".equalsIgnoreCase(filterStatus)) {
                matchesStatus = (a.getIsCompleted() == 1);
            }

            if (matchesSubject && matchesStatus) {
                allAssignments.add(a);
            }
        }

        filterList(searchView.getQuery().toString());
    }

    private void filterList(String query) {
        filteredAssignments.clear();
        if (query == null || query.trim().isEmpty()) {
            filteredAssignments.addAll(allAssignments);
        } else {
            String lower = query.toLowerCase().trim();
            for (Assignment a : allAssignments) {
                if (a.getTitle().toLowerCase().contains(lower) ||
                        a.getSubject().toLowerCase().contains(lower)) {
                    filteredAssignments.add(a);
                }
            }
        }
        adapter.updateList(filteredAssignments);
        checkEmptyState();
    }

    private void checkEmptyState() {
        if (filteredAssignments.isEmpty()) {
            layoutEmptyState.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
        } else {
            layoutEmptyState.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
        }
    }
}