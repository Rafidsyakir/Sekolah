package com.example.trifhop.data.model

import com.google.gson.annotations.SerializedName

data class Wallet(
    @SerializedName("id")
    val id: Int = 0,

    @SerializedName("user_id")
    val userId: Int = 0,

    @SerializedName("balance")
    val balance: Double = 0.0,

    @SerializedName("formatted_balance")
    val formattedBalance: String = "Rp 0",

    @SerializedName("transactions")
    val transactions: List<WalletTransaction> = emptyList(),

    @SerializedName("updated_at")
    val updatedAt: String? = null
)

data class WalletTransaction(
    @SerializedName("id")
    val id: Int = 0,

    @SerializedName("type")
    val type: String = "credit", // credit | debit

    @SerializedName("amount")
    val amount: Double = 0.0,

    @SerializedName("formatted_amount")
    val formattedAmount: String = "Rp 0",

    @SerializedName("balance_after")
    val balanceAfter: Double = 0.0,

    @SerializedName("status")
    val status: String = "completed",

    @SerializedName("description")
    val description: String? = null,

    @SerializedName("reference_type")
    val referenceType: String? = null,

    @SerializedName("reference_id")
    val referenceId: Int? = null,

    @SerializedName("created_at")
    val createdAt: String? = null
)

data class WalletResponse(
    @SerializedName("success")
    val success: Boolean = false,

    @SerializedName("message")
    val message: String = "",

    @SerializedName("data")
    val data: Wallet? = null
)

data class WithdrawRequest(
    @SerializedName("amount")
    val amount: Double,

    @SerializedName("bank_name")
    val bankName: String,

    @SerializedName("account_number")
    val accountNumber: String,

    @SerializedName("account_name")
    val accountName: String
)

data class WithdrawResponse(
    @SerializedName("success")
    val success: Boolean = false,

    @SerializedName("message")
    val message: String = "",

    @SerializedName("data")
    val data: WithdrawData? = null
)

data class WithdrawData(
    @SerializedName("wallet")
    val wallet: Wallet? = null,

    @SerializedName("transaction")
    val transaction: WalletTransaction? = null
)

data class ConfirmReceivedResponse(
    @SerializedName("success")
    val success: Boolean = false,

    @SerializedName("message")
    val message: String = "",

    @SerializedName("data")
    val data: Order? = null,

    @SerializedName("already_confirmed")
    val alreadyConfirmed: Boolean = false,

    @SerializedName("credited_total")
    val creditedTotal: Double = 0.0
)
