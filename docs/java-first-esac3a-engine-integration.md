# ESAC3A physical engine adapter boundary

The exact original 22-field ESAC3A fixture selects its native cold source and
the separate ESAC3A_NATIVE physical Core owner. Fixture bytes, parser cardinality,
retained compatibility factory routing and numerical defaults remain unchanged.

```mermaid
flowchart LR
    Record[Original native record] --> Cold[Typed data and command snapshot]
    Cold --> Row[ESAC3A_NATIVE row]
    GENROU -->|normalized VT and exciter-base LADIFD| Row
    Row -->|delivered EFD| GENROU
```

Core owns the primary-diagram model, state/parameter map and independent
component/native/coupled qualification. Plugin verifies strict receiving,
installed-artifact wiring, flat operation without native numerical initialization,
backend agreement through the original fault, exact public replay, frozen source
policy/commands and read-only six-channel recording. No extra current conversion,
supply multiplier or speed edge is introduced.

The physical owner selects UEL before rate feedback; the retained port keeps its
separate compatibility law. Positive TE/TF are required in the native physical
domain. Arbitrary active limiter/PSS owners and unsupported compensation paths
are not admitted by this check. The selected Core coupled reference requires
interior field storage and localizes rectifier branch crossings without changing
the physical law or channel limits. Active-field moving-constraint reference,
loaded external field-limit, broader system/performance/release gates remain open.

This boundary qualification uses selected methods only and reuses unchanged
Core model evidence. It makes no universal variant or speedup claim.
