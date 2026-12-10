package FelixVal05.projectdompetku

import FelixVal05.projectdompetku.database.Budget
import FelixVal05.projectdompetku.databinding.ItemBudgetBinding
import FelixVal05.projectdompetku.helper.BudgetHelper
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView

class adapterBudget(private val listBudget: MutableList<Budget>): RecyclerView.Adapter<adapterBudget.ListViewHolder>() {
    private lateinit var onItemClickCallBack: OnItemClickCallBack

    interface OnItemClickCallBack {
        fun onItemClicked(pos: Int)
        fun delData(pos: Int)
        fun syncData(pos: Int)
    }

    fun setOnItemClickCallBack(onItemClickCallBack: OnItemClickCallBack) {
        this.onItemClickCallBack = onItemClickCallBack
    }

    class ListViewHolder(val binding: ItemBudgetBinding): RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): adapterBudget.ListViewHolder {
        val binding = ItemBudgetBinding.inflate(LayoutInflater.from(parent.context),parent,false)
        return ListViewHolder(binding)
    }

    override fun getItemCount(): Int {
        return listBudget.size
    }

    override fun onBindViewHolder(holder: ListViewHolder, position: Int) {
        val budget = listBudget[position]
        val terpakai = BudgetHelper.hitungTerpakai(holder.itemView.context, budget.kategori.toString())
        val persen = BudgetHelper.hitungPersen(terpakai, budget.batas)

        holder.binding.tvKategoriBudget.text = budget.kategori
        holder.binding.tvTerpakai.text = "Rp $terpakai / Rp ${budget.batas}"

        if (persen >= 100) {
            holder.binding.tvPersen.text = "$persen% • Terlampaui!"
        }
        else if (persen >= 80) {
            holder.binding.tvPersen.text = "$persen% • Hampir habis"
        }
        else {
            holder.binding.tvPersen.text = "$persen% • Aman"
        }

        if (persen > 100) {
            holder.binding.pbBudget.progress = 100
        }
        else {
            holder.binding.pbBudget.progress = persen
        }

        if (budget.sync) {
            holder.binding.tvStatusBudget.text = "✓ Sudah Sync"
        }
        else {
            holder.binding.tvStatusBudget.text = "• Belum Sync"
        }

        holder.itemView.setOnClickListener {
            val pos = holder.bindingAdapterPosition
            if (pos != RecyclerView.NO_POSITION && ::onItemClickCallBack.isInitialized) {
                onItemClickCallBack.onItemClicked(pos)
            }
        }

        holder.binding.btnHapusBudget.setOnClickListener {
            val pos = holder.bindingAdapterPosition
            if (pos != RecyclerView.NO_POSITION && ::onItemClickCallBack.isInitialized){
                onItemClickCallBack.delData(pos)
            }
        }

        holder.binding.btnSyncBudget.setOnClickListener {
            val pos = holder.bindingAdapterPosition
            if (pos != RecyclerView.NO_POSITION && ::onItemClickCallBack.isInitialized) {
                onItemClickCallBack.syncData(pos)
            }
        }
    }

    fun isiData(list: List<Budget>) {
        listBudget.clear()
        listBudget.addAll(list)
        notifyDataSetChanged()
    }
}