export default function SearchSortBar({
  primaryLabel,
  primaryValue,
  onPrimaryChange,
  secondaryLabel,
  secondaryValue,
  onSecondaryChange,
  sortBy,
  onSortByChange,
  sortDir,
  onSortDirChange,
  sortOptions,
}) {
  return (
    <div style={{ display: "flex", gap: "0.75rem", flexWrap: "wrap", marginBottom: "1rem" }}>
      <input
        type="text"
        placeholder={primaryLabel}
        value={primaryValue}
        onChange={(e) => onPrimaryChange(e.target.value)}
      />
      <input
        type="text"
        placeholder={secondaryLabel}
        value={secondaryValue}
        onChange={(e) => onSecondaryChange(e.target.value)}
      />
      <select value={sortBy} onChange={(e) => onSortByChange(e.target.value)}>
        {sortOptions.map((opt) => (
          <option key={opt.value} value={opt.value}>
            Sort by: {opt.label}
          </option>
        ))}
      </select>
      <select value={sortDir} onChange={(e) => onSortDirChange(e.target.value)}>
        <option value="ASC">Ascending (A→Z / Low→High)</option>
        <option value="DESC">Descending (Z→A / High→Low)</option>
      </select>
    </div>
  );
}