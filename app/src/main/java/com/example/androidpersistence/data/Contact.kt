package com.example.androidpersistence.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "contacts")
data class Contact(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val name: String,
    val email: String,
    val dob: String,  // Date of Birth stored as String (e.g., "25/12/1995")
    val avatarResId: Int
)
