package com.tienda.auth.entity;

public enum Role {
    /** Cliente: solo accede a la tienda y a sus propios pedidos. */
    CLIENT,
    /** Vendedor: ve productos y órdenes, sin poder modificar el sistema. */
    SELLER,
    /** Administrador: acceso total. */
    ADMIN
}
