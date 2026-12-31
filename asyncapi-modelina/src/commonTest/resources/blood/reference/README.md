# Blood reference models

What the generator must write, compared whole by `BloodReferenceTest`. Not oracle goldens: upstream Modelina has no Blood
generator. One namespace per input and options, listed in that test; the inputs are in `testing/oracle/inputs` or in
`../inputs`.

The `*_tests.blood` files are written by hand, with payloads taken from the schemas, not from the models. Run them after
any change here: `sh testing/blood/reference.sh`.
