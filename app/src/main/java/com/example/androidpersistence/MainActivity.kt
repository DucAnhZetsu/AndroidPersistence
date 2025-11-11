package com.example.androidpersistence

import android.app.DatePickerDialog
import android.app.Dialog
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import com.example.androidpersistence.adapter.ContactAdapter
import com.example.androidpersistence.data.Contact
import com.example.androidpersistence.viewmodel.ContactViewModel
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.textfield.TextInputEditText
import java.util.Calendar

class MainActivity : AppCompatActivity() {

    private lateinit var contactViewModel: ContactViewModel
    private lateinit var adapter: ContactAdapter
    private var selectedAvatarResId: Int = R.drawable.image1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Initialize ViewModel
        contactViewModel = ViewModelProvider(this)[ContactViewModel::class.java]

        // Setup RecyclerView
        val recyclerView = findViewById<RecyclerView>(R.id.recyclerView)
        adapter = ContactAdapter { contact ->
            // Handle contact click - show edit/delete options
            showContactOptionsDialog(contact)
        }
        recyclerView.adapter = adapter

        // Add swipe to delete
        setupSwipeToDelete(recyclerView)

        // Observe contacts from database
        contactViewModel.allContacts.observe(this) { contacts ->
            contacts?.let { adapter.submitList(it) }
        }

        // Setup FAB
        val fab = findViewById<FloatingActionButton>(R.id.fabAddContact)
        fab.setOnClickListener {
            showAddContactDialog()
        }
    }

    private fun setupSwipeToDelete(recyclerView: RecyclerView) {
        val itemTouchHelper = ItemTouchHelper(object : ItemTouchHelper.SimpleCallback(
            0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT
        ) {
            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean = false

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val position = viewHolder.adapterPosition
                val contact = adapter.currentList[position]

                // Delete contact
                contactViewModel.deleteContact(contact)
                Toast.makeText(
                    this@MainActivity,
                    "${contact.name} deleted",
                    Toast.LENGTH_SHORT
                ).show()
            }
        })
        itemTouchHelper.attachToRecyclerView(recyclerView)
    }

    private fun showContactOptionsDialog(contact: Contact) {
        val options = arrayOf("Edit", "Delete")

        AlertDialog.Builder(this)
            .setTitle(contact.name)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> showEditContactDialog(contact) // Edit
                    1 -> showDeleteDialog(contact)      // Delete
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showDeleteDialog(contact: Contact) {
        AlertDialog.Builder(this)
            .setTitle("Delete Contact")
            .setMessage("Delete ${contact.name}?")
            .setPositiveButton("Delete") { _, _ ->
                contactViewModel.deleteContact(contact)
                Toast.makeText(this, "${contact.name} deleted", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showEditContactDialog(contact: Contact) {
        val dialog = Dialog(this)
        dialog.setContentView(R.layout.dialog_add_contact)
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.9).toInt(),
            android.view.ViewGroup.LayoutParams.WRAP_CONTENT
        )

        // Set current contact data
        selectedAvatarResId = contact.avatarResId

        // Get views
        val etName = dialog.findViewById<TextInputEditText>(R.id.etName)
        val etEmail = dialog.findViewById<TextInputEditText>(R.id.etEmail)
        val etDob = dialog.findViewById<TextInputEditText>(R.id.etDob)
        val ivSelectedAvatar = dialog.findViewById<ImageView>(R.id.ivSelectedAvatar)
        val btnSave = dialog.findViewById<MaterialButton>(R.id.btnSave)
        val btnCancel = dialog.findViewById<MaterialButton>(R.id.btnCancel)

        // Pre-fill with existing data
        etName.setText(contact.name)
        etEmail.setText(contact.email)
        etDob.setText(contact.dob)
        ivSelectedAvatar.setImageResource(contact.avatarResId)
        btnSave.text = "Update"

        // Setup Date Picker for DOB field
        etDob.isFocusable = false
        etDob.isClickable = true
        etDob.setOnClickListener {
            showDatePicker { selectedDate ->
                etDob.setText(selectedDate)
            }
        }

        // Avatar selection
        val avatarIds = listOf(
            R.id.ivAvatar1 to R.drawable.image1,
            R.id.ivAvatar2 to R.drawable.image2,
            R.id.ivAvatar3 to R.drawable.image3,
            R.id.ivAvatar4 to R.drawable.image4,
            R.id.ivAvatar5 to R.drawable.image5
        )

        // Highlight current avatar
        val currentAvatarViewId = avatarIds.find { it.second == contact.avatarResId }?.first
        if (currentAvatarViewId != null) {
            highlightSelectedAvatar(dialog, currentAvatarViewId, avatarIds.map { it.first })
        }

        avatarIds.forEach { (viewId, drawableId) ->
            dialog.findViewById<ImageView>(viewId).setOnClickListener {
                selectedAvatarResId = drawableId
                ivSelectedAvatar.setImageResource(selectedAvatarResId)
                highlightSelectedAvatar(dialog, viewId, avatarIds.map { it.first })
            }
        }

        // Update button
        btnSave.setOnClickListener {
            val name = etName.text.toString().trim()
            val email = etEmail.text.toString().trim()
            val dob = etDob.text.toString().trim()

            if (name.isEmpty() || email.isEmpty() || dob.isEmpty()) {
                Toast.makeText(
                    this,
                    R.string.error_empty_fields,
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            val updatedContact = contact.copy(
                name = name,
                email = email,
                dob = dob,
                avatarResId = selectedAvatarResId
            )

            contactViewModel.updateContact(updatedContact)
            dialog.dismiss()
            Toast.makeText(this, "Contact updated!", Toast.LENGTH_SHORT).show()
        }

        // Cancel button
        btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun showAddContactDialog() {
        val dialog = Dialog(this)
        dialog.setContentView(R.layout.dialog_add_contact)
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.9).toInt(),
            android.view.ViewGroup.LayoutParams.WRAP_CONTENT
        )

        // Reset selected avatar
        selectedAvatarResId = R.drawable.image1

        // Get views
        val etName = dialog.findViewById<TextInputEditText>(R.id.etName)
        val etEmail = dialog.findViewById<TextInputEditText>(R.id.etEmail)
        val etDob = dialog.findViewById<TextInputEditText>(R.id.etDob)
        val ivSelectedAvatar = dialog.findViewById<ImageView>(R.id.ivSelectedAvatar)
        val btnSave = dialog.findViewById<MaterialButton>(R.id.btnSave)
        val btnCancel = dialog.findViewById<MaterialButton>(R.id.btnCancel)

        // Setup Date Picker for DOB field
        etDob.isFocusable = false
        etDob.isClickable = true
        etDob.setOnClickListener {
            showDatePicker { selectedDate ->
                etDob.setText(selectedDate)
            }
        }

        // Avatar selection
        val avatarIds = listOf(
            R.id.ivAvatar1 to R.drawable.image1,
            R.id.ivAvatar2 to R.drawable.image2,
            R.id.ivAvatar3 to R.drawable.image3,
            R.id.ivAvatar4 to R.drawable.image4,
            R.id.ivAvatar5 to R.drawable.image5
        )

        avatarIds.forEach { (viewId, drawableId) ->
            dialog.findViewById<ImageView>(viewId).setOnClickListener {
                selectedAvatarResId = drawableId
                ivSelectedAvatar.setImageResource(selectedAvatarResId)
                // Add visual feedback
                highlightSelectedAvatar(dialog, viewId, avatarIds.map { it.first })
            }
        }

        // Save button
        btnSave.setOnClickListener {
            val name = etName.text.toString().trim()
            val email = etEmail.text.toString().trim()
            val dob = etDob.text.toString().trim()

            if (name.isEmpty() || email.isEmpty() || dob.isEmpty()) {
                Toast.makeText(
                    this,
                    R.string.error_empty_fields,
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            val contact = Contact(
                name = name,
                email = email,
                dob = dob,
                avatarResId = selectedAvatarResId
            )

            contactViewModel.insertContact(contact)
            dialog.dismiss()
            Toast.makeText(this, "Contact added!", Toast.LENGTH_SHORT).show()
        }

        // Cancel button
        btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun showDatePicker(onDateSelected: (String) -> Unit) {
        val calendar = Calendar.getInstance()
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        val datePickerDialog = DatePickerDialog(
            this,
            { _, selectedYear, selectedMonth, selectedDay ->
                // Format: DD/MM/YYYY
                val formattedDate = String.format(
                    "%02d/%02d/%04d",
                    selectedDay,
                    selectedMonth + 1, // Month is 0-indexed
                    selectedYear
                )
                onDateSelected(formattedDate)
            },
            year,
            month,
            day
        )

        // Set max date to today (can't select future dates)
        datePickerDialog.datePicker.maxDate = System.currentTimeMillis()

        // Optional: Set min date to 100 years ago
        calendar.add(Calendar.YEAR, -100)
        datePickerDialog.datePicker.minDate = calendar.timeInMillis

        datePickerDialog.show()
    }

    private fun highlightSelectedAvatar(dialog: Dialog, selectedId: Int, allIds: List<Int>) {
        allIds.forEach { id ->
            val imageView = dialog.findViewById<ImageView>(id)
            if (id == selectedId) {
                imageView.alpha = 1.0f
                imageView.scaleX = 1.1f
                imageView.scaleY = 1.1f
            } else {
                imageView.alpha = 0.5f
                imageView.scaleX = 1.0f
                imageView.scaleY = 1.0f
            }
        }
    }
}