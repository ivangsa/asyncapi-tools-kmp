# Blood reference models

Written by hand: the Blood 0.0.25 code that the generator must produce. Not oracle goldens: upstream Modelina has no
Blood generator. One namespace per input; `order`, `constrained`, `described`, `collisions`, `consts`, `pets` and `oneof`
come from `testing/oracle/inputs` (`anyof.yml` gives the same models as `oneof.yml`). `variants`, `recursive` and `fields`
are cases that those inputs miss.

`blood check . && blood test` in this directory. The payloads of the tests are written from the schemas.
