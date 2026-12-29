package com.example.starwarsgarage.data.remote

import com.example.starwarsgarage.data.local.entity.StarshipItemEntity

fun StarshipBasic.toEntity() = StarshipItemEntity(
    id = id,
    name = name,
    description = description,
    image = image
)
