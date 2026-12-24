package com.lucasrech.thebill.data.repository

import com.lucasrech.thebill.data.local.Database
import com.lucasrech.thebill.domain.repository.CardRepository
import com.lucasrech.thebill.domain.repository.PurchaseRepository

/** Usado só pelas telas da etapa 1 (HomeScreen e MainActivity). A integração remove. */
class Repository(database: Database) :
    CardRepository by SqliteCardRepository(database),
    PurchaseRepository by SqlitePurchaseRepository(database)
