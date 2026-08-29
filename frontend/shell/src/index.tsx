/**
 * Frontera asincrona exigida por Module Federation.
 *
 * El import dinamico deja que el runtime negocie las dependencias compartidas
 * (React como singleton) antes de que se evalue el primer modulo de la
 * aplicacion.
 */
import('./bootstrap');

export {};
