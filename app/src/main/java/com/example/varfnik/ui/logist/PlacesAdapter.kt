package com.example.varfnik.ui.logist

import android.content.Context
import android.widget.ArrayAdapter
import android.widget.Filter

class PlacesAdapter(
    context: Context
) : ArrayAdapter<String>(context, android.R.layout.simple_dropdown_item_1line) {

    private var suggestions = listOf<String>()
    private val addresses = mutableMapOf<String, Pair<Double, Double>>()

    override fun getCount(): Int = suggestions.size

    override fun getItem(position: Int): String? {
        return if (position < suggestions.size) suggestions[position] else null
    }

    fun getCoordinatesForAddress(address: String): Pair<Double, Double>? {
        return addresses[address]
    }

    override fun getFilter(): Filter = object : Filter() {
        override fun performFiltering(constraint: CharSequence?): FilterResults {
            val results = FilterResults()
            val query = constraint?.toString()?.trim() ?: ""

            if (query.length < 2) {
                results.values = emptyList<String>()
                results.count = 0
                return results
            }

            val localResults = localCitySearch(query)
            if (localResults.isNotEmpty()) {
                results.values = localResults
                results.count = localResults.size
                addresses.clear()
                for (city in localResults) {
                    val coords = getLocalCityCoordinates(city)
                    if (coords != null) {
                        addresses[city] = coords
                    }
                }
                suggestions = localResults
            } else {
                results.values = emptyList<String>()
                results.count = 0
            }

            return results
        }

        @Suppress("UNCHECKED_CAST")
        override fun publishResults(constraint: CharSequence?, results: FilterResults?) {
            if (results != null && results.count > 0) {
                val newSuggestions = results.values as? List<String> ?: emptyList()
                suggestions = newSuggestions
                notifyDataSetChanged()
            } else {
                suggestions = emptyList()
                notifyDataSetInvalidated()
            }
        }
    }

    private fun localCitySearch(query: String): List<String> {
        val queryLower = query.lowercase()
        val cities = listOf(
            "Москва", "Санкт-Петербург", "Новосибирск", "Екатеринбург", "Казань",
            "Нижний Новгород", "Челябинск", "Омск", "Самара", "Ростов-на-Дону",
            "Уфа", "Красноярск", "Пермь", "Воронеж", "Волгоград", "Краснодар",
            "Саратов", "Тюмень", "Тольятти", "Ижевск", "Барнаул", "Ульяновск",
            "Иркутск", "Хабаровск", "Ярославль", "Владивосток", "Махачкала",
            "Томск", "Оренбург", "Кемерово", "Новокузнецк", "Рязань", "Астрахань",
            "Набережные Челны", "Пенза", "Липецк", "Киров", "Тула", "Чебоксары",
            "Калининград", "Курск", "Брянск", "Магнитогорск", "Иваново", "Тверь",
            "Ставрополь", "Белгород", "Сочи", "Владимир"
        )

        return cities.filter { it.lowercase().contains(queryLower) }
    }

    private fun getLocalCityCoordinates(city: String): Pair<Double, Double>? {
        val cityCoords = mapOf(
            "Москва" to Pair(55.751244, 37.618423),
            "Санкт-Петербург" to Pair(59.934280, 30.335099),
            "Новосибирск" to Pair(55.008353, 82.935733),
            "Екатеринбург" to Pair(56.838926, 60.605703),
            "Казань" to Pair(55.788740, 49.122140),
            "Нижний Новгород" to Pair(56.296503, 43.936059),
            "Челябинск" to Pair(55.164441, 61.436843),
            "Омск" to Pair(54.989342, 73.368212),
            "Самара" to Pair(53.195877, 50.100202),
            "Ростов-на-Дону" to Pair(47.222078, 39.720358),
            "Уфа" to Pair(54.734852, 55.957855),
            "Красноярск" to Pair(56.015283, 92.893247),
            "Пермь" to Pair(58.010412, 56.229397),
            "Воронеж" to Pair(51.660781, 39.200269),
            "Волгоград" to Pair(48.707103, 44.516939),
            "Краснодар" to Pair(45.035470, 38.975313),
            "Тюмень" to Pair(57.153033, 65.534328),
            "Сочи" to Pair(43.585478, 39.723126),
            "Калининград" to Pair(54.707443, 20.506915),
            "Владивосток" to Pair(43.115136, 131.885575),
            "Хабаровск" to Pair(48.480223, 135.071908)
        )
        return cityCoords[city]
    }
}