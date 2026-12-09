// Renders the embedded document with the standalone @asyncapi/react-component bundle (loaded before this script).
(function () {
  var schema = JSON.parse(document.getElementById('asyncapi-document').textContent);
  var config = JSON.parse(document.getElementById('asyncapi-config').textContent);
  AsyncApiStandalone.render({ schema: schema, config: config }, document.getElementById('root'));
})();
