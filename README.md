# dotmark

## Sincronización con Syncthing

dotmark escribe cada cambio en un archivo temporal oculto, `.<nombre>.dotmark-tmp`, en la misma carpeta que el diario, y después lo renombra sobre el diario. Así el diario nunca queda a medio escribir.

Para que Syncthing no sincronice ese archivo temporal, añade la regla siguiente al `.stignore` de la carpeta de Syncthing donde está el diario. La app no muestra esta regla.

```
.*.dotmark-tmp
```
