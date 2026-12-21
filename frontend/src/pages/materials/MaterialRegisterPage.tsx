import { useEffect, useState } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { useNavigate } from "react-router-dom";
import { registerMaterial } from "@/api/materials";
import { listCategories } from "@/api/categories";
import { searchPersons } from "@/api/persons";
import { listEntities } from "@/api/entities";
import type { Category, Person, ResponsibleEntity } from "@/types/api";
import { Card } from "@/components/Card";
import { Button } from "@/components/Button";
import { Input } from "@/components/Input";
import { Field } from "@/components/Field";
import { useToast } from "@/components/Toast";

const schema = z.object({
  equipmentType: z.enum(["DESKTOP_COMPUTER", "LAPTOP_COMPUTER", "PROJECTOR"]),
  brand: z.string().min(1, "Brand is required").max(100),
  model: z.string().min(1, "Model is required").max(100),
  serialNumber: z.string().max(100).optional().or(z.literal("")),
  assetTag: z.string().max(100).optional().or(z.literal("")),
  categoryId: z.coerce.number().int().positive("Category is required"),
  ownershipType: z.enum(["UNIVERSITY_OWNED", "PERSONALLY_OWNED"]),
  personId: z.coerce.number().optional().nullable(),
  entityId: z.coerce.number().optional().nullable(),
  description: z.string().max(500).optional().or(z.literal("")),
  alternativeDescription: z.string().max(500).optional().or(z.literal("")),
  initialStatus: z.enum(["INSIDE", "OUTSIDE", ""]).optional(),
}).superRefine((data, ctx) => {
  const hasPerson = !!data.personId;
  const hasEntity = !!data.entityId;
  if (hasPerson && hasEntity) {
    ctx.addIssue({ code: z.ZodIssueCode.custom, message: "Exactly one of person or entity must be set", path: ["personId"] });
  }
  if (!hasPerson && !hasEntity) {
    ctx.addIssue({ code: z.ZodIssueCode.custom, message: "One owner is required", path: ["personId"] });
  }
  if (data.ownershipType === "PERSONALLY_OWNED" && !hasPerson) {
    ctx.addIssue({ code: z.ZodIssueCode.custom, message: "Personally owned materials require a person owner", path: ["personId"] });
  }
  const noIdentifier = !data.serialNumber?.trim() && !data.assetTag?.trim();
  if (noIdentifier && !data.alternativeDescription?.trim()) {
    ctx.addIssue({ code: z.ZodIssueCode.custom, message: "Provide an alternative description when there is no serial number or asset tag", path: ["alternativeDescription"] });
  }
});

type FormValues = z.infer<typeof schema>;

export function MaterialRegisterPage() {
  const navigate = useNavigate();
  const toast = useToast();
  const [busy, setBusy] = useState(false);
  const [categories, setCategories] = useState<Category[]>([]);
  const [persons, setPersons] = useState<Person[]>([]);
  const [entities, setEntities] = useState<ResponsibleEntity[]>([]);

  useEffect(() => {
    listCategories().then(setCategories).catch(() => {});
    searchPersons().then(setPersons).catch(() => {});
    listEntities().then(setEntities).catch(() => {});
  }, []);

  const { register, handleSubmit, watch, formState: { errors } } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: {
      equipmentType: "LAPTOP_COMPUTER", brand: "", model: "",
      serialNumber: "", assetTag: "", categoryId: 0,
      ownershipType: "PERSONALLY_OWNED",
      personId: null, entityId: null,
      description: "", alternativeDescription: "",
      initialStatus: "",
    },
  });

  const ownershipType = watch("ownershipType");
  const noIdentifier = !watch("serialNumber") && !watch("assetTag");

  async function onSubmit(values: FormValues) {
    setBusy(true);
    try {
      await registerMaterial({
        equipmentType: values.equipmentType,
        brand: values.brand.trim(),
        model: values.model.trim(),
        serialNumber: values.serialNumber?.trim() || null,
        assetTag: values.assetTag?.trim() || null,
        categoryId: values.categoryId,
        ownershipType: values.ownershipType,
        personId: values.personId || null,
        entityId: values.entityId || null,
        description: values.description?.trim() || null,
        alternativeDescription: values.alternativeDescription?.trim() || null,
        initialStatus: values.initialStatus || null,
      });
      toast.success("Material registered");
      navigate("/materials");
    } catch (e: any) {
      toast.error(e?.message ?? "Registration failed");
    } finally {
      setBusy(false);
    }
  }

  return (
    <Card title="Register material">
      <form onSubmit={handleSubmit(onSubmit)}>
        <Field label="Equipment type" required error={errors.equipmentType?.message}>
          <select {...register("equipmentType")}>
            <option value="DESKTOP_COMPUTER">Desktop computer</option>
            <option value="LAPTOP_COMPUTER">Laptop computer</option>
            <option value="PROJECTOR">Projector</option>
          </select>
        </Field>

        <Field label="Brand / manufacturer" required error={errors.brand?.message}>
          <Input hasError={!!errors.brand} {...register("brand")} />
        </Field>

        <Field label="Model" required error={errors.model?.message}>
          <Input hasError={!!errors.model} {...register("model")} />
        </Field>

        <Field label="Serial number (optional)" error={errors.serialNumber?.message}>
          <Input {...register("serialNumber")} />
        </Field>

        <Field label="Asset tag (optional)" error={errors.assetTag?.message}>
          <Input {...register("assetTag")} />
        </Field>

        {noIdentifier && (
          <Field label="Alternative description" required error={errors.alternativeDescription?.message}
                 hint="Required because no serial number or asset tag is present">
            <Input hasError={!!errors.alternativeDescription} {...register("alternativeDescription")} />
          </Field>
        )}

        <Field label="Category" required error={errors.categoryId?.message}>
          <select {...register("categoryId")}>
            <option value={0}>-- Select --</option>
            {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
          </select>
        </Field>

        <Field label="Ownership type" required>
          <select {...register("ownershipType")}>
            <option value="PERSONALLY_OWNED">Personally owned</option>
            <option value="UNIVERSITY_OWNED">University owned</option>
          </select>
        </Field>

        <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: 16 }}>
          <Field label="Owner ? person" error={errors.personId?.message}>
            <select {...register("personId")}>
              <option value="">-- none --</option>
              {persons.map((p) => <option key={p.id} value={p.id}>{p.fullName}</option>)}
            </select>
          </Field>

          {ownershipType === "UNIVERSITY_OWNED" && (
            <Field label="Owner ? responsible entity" error={errors.entityId?.message}>
              <select {...register("entityId")}>
                <option value="">-- none --</option>
                {entities.map((e) => <option key={e.id} value={e.id}>{e.name}</option>)}
              </select>
            </Field>
          )}
        </div>

        <Field label="Description (optional)">
          <Input {...register("description")} />
        </Field>

        <Field label="Initial status (optional)">
          <select {...register("initialStatus")}>
            <option value="">Default (OUTSIDE)</option>
            <option value="OUTSIDE">OUTSIDE</option>
            <option value="INSIDE">INSIDE (university-owned opening)</option>
          </select>
        </Field>

        <div style={{ display: "flex", gap: 8, marginTop: 20 }}>
          <Button type="button" onClick={() => navigate("/materials")}>Cancel</Button>
          <Button variant="primary" type="submit" loading={busy}>Save material</Button>
        </div>
      </form>
    </Card>
  );
}
