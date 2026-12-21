import { describe, it, expect } from "vitest";
import { render, screen } from "@testing-library/react";
import { Badge } from "../Badge";

describe("Badge", () => {
  it("renders the raw value when no label is given", () => {
    render(<Badge value="SUCCESS" />);
    expect(screen.getByText("SUCCESS")).toBeInTheDocument();
  });
  it("renders the custom label when given", () => {
    render(<Badge value="ACTIVE" label="ENABLED" />);
    expect(screen.getByText("ENABLED")).toBeInTheDocument();
  });
  it("applies the success class for known success values", () => {
    const { container } = render(<Badge value="APPROVED" />);
    expect(container.firstChild).toHaveClass("badge-success");
  });
  it("applies the danger class for known danger values", () => {
    const { container } = render(<Badge value="BLOCKED" />);
    expect(container.firstChild).toHaveClass("badge-danger");
  });
});
