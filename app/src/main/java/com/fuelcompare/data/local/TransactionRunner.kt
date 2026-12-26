package com.fuelcompare.data.local

import androidx.room.withTransaction
import javax.inject.Inject
import javax.inject.Singleton

// FC-026: ejecuta la importación de la copia de seguridad en una transacción Room.
interface TransactionRunner {
    suspend fun <T> run(block: suspend () -> T): T
}

@Singleton
class RoomTransactionRunner @Inject constructor(
    private val database: FuelDatabase
) : TransactionRunner {
    override suspend fun <T> run(block: suspend () -> T): T = database.withTransaction(block)
}
