package com.db.testcontainersdemo.service

class ProductNotAvailableException(productId: String) :
    RuntimeException("Product is not available: $productId")
