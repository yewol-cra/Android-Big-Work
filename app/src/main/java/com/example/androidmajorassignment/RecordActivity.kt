package com.example.androidmajorassignment

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.androidmajorassignment.data.GameRepository
import com.example.androidmajorassignment.data.RecordItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 历史战绩页：从 t_record 表读取最近 50 条记录并用 ListView 展示。
 */
class RecordActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_record)

        val records = GameRepository(this).loadRecords()
        val listView = findViewById<ListView>(R.id.lv_records)
        val emptyText = findViewById<TextView>(R.id.tv_empty)

        if (records.isEmpty()) {
            emptyText.visibility = View.VISIBLE
        } else {
            listView.adapter = RecordAdapter(this, records)
        }

        findViewById<Button>(R.id.btn_back).setOnClickListener { finish() }
    }

    /** 战绩列表适配器：复用 item_record 布局并填充关卡、结果、分数与时间 */
    private class RecordAdapter(
        context: Context,
        private val items: List<RecordItem>
    ) : ArrayAdapter<RecordItem>(context, R.layout.item_record, items) {

        private val inflater = LayoutInflater.from(context)
        private val dateFormat = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val view = convertView ?: inflater.inflate(R.layout.item_record, parent, false)
            val item = items[position]
            val res = view.context

            val result = res.getString(
                if (item.win) R.string.record_result_win else R.string.record_result_lose
            )
            view.findViewById<TextView>(R.id.tv_record_title).text =
                res.getString(R.string.record_item_title, item.level, result)
            view.findViewById<TextView>(R.id.tv_record_date).text =
                res.getString(
                    R.string.record_date,
                    dateFormat.format(Date(item.createdAt)),
                    item.durationSec
                )
            view.findViewById<TextView>(R.id.tv_record_score).text =
                res.getString(R.string.record_score, item.score)
            return view
        }
    }
}
