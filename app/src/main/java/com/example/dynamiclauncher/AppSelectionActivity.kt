package com.example.dynamiclauncher

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class AppSelectionActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var saveButton: Button
    private lateinit var selectedPackages: HashSet<String>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_app_selection)

        recyclerView = findViewById(R.id.selectionRecyclerView)
        saveButton = findViewById(R.id.saveButton)

        val sharedPrefs = getSharedPreferences("LauncherPrefs", Context.MODE_PRIVATE)
        val csv = sharedPrefs.getString("selected_apps_ordered", "") ?: ""
        val currentOrder = csv.split(",").filter { it.isNotEmpty() }
        selectedPackages = HashSet(currentOrder)

        val allApps = getAllApps()
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = AppSelectionAdapter(allApps, selectedPackages)

        saveButton.setOnClickListener {
            // Preserve order: filter existing, then append new ones
            val updatedOrder = currentOrder.filter { selectedPackages.contains(it) }.toMutableList()
            val newlySelected = selectedPackages.filter { !currentOrder.contains(it) }
            updatedOrder.addAll(newlySelected)

            val newCsv = updatedOrder.joinToString(",")
            sharedPrefs.edit().putString("selected_apps_ordered", newCsv).apply()
            finish()
        }
    }

    private fun getAllApps(): List<AppModel> {
        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = pm.queryIntentActivities(intent, 0)
        return resolveInfos.map {
            AppModel(
                it.loadLabel(pm).toString(),
                it.activityInfo.packageName,
                it.loadIcon(pm)
            )
        }.sortedBy { it.name.lowercase() }
    }

    class AppSelectionAdapter(
        private val apps: List<AppModel>,
        private val selectedPackages: MutableSet<String>
    ) : RecyclerView.Adapter<AppSelectionAdapter.ViewHolder>() {

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val icon: ImageView = view.findViewById(R.id.appIcon)
            val name: TextView = view.findViewById(R.id.appName)
            val checkBox: CheckBox = view.findViewById(R.id.appCheckBox)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_app_selection, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val app = apps[position]
            holder.name.text = app.name
            holder.icon.setImageDrawable(app.icon)

            holder.checkBox.setOnCheckedChangeListener(null)
            holder.checkBox.isChecked = selectedPackages.contains(app.packageName)

            holder.checkBox.setOnCheckedChangeListener { _, isChecked ->
                if (isChecked) {
                    selectedPackages.add(app.packageName)
                } else {
                    selectedPackages.remove(app.packageName)
                }
            }

            holder.itemView.setOnClickListener {
                holder.checkBox.toggle()
            }
        }

        override fun getItemCount() = apps.size
    }
}
