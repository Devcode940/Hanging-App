package com.floatingbrowser.database

import androidx.room.*

@Dao
interface PasswordDao {
    @Query("SELECT * FROM passwords WHERE domain = :domain LIMIT 1")
    suspend fun getByDomain(domain: String): PasswordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(password: PasswordEntity)

    @Delete
    suspend fun delete(password: PasswordEntity)

    @Query("SELECT * FROM passwords")
    suspend fun getAll(): List<PasswordEntity>
}
