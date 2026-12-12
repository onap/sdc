# SDC maintenance tools

The `asdctool` module packages the full set of maintenance utilities. The `asdctool-db` module builds the Cassandra init image used by [sdc-cs](https://git.onap.org/oom/tree/kubernetes/sdc/components/sdc-cs).

## Build the Cassandra init image

Run this command from the repository root to build `sdc-cassandra-init` and its required modules.

```sh
mvn -pl asdctool-db -am install -Pdocker -DskipTests
```
